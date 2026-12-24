package cn.iocoder.yudao.module.ai1.service.model;

import cn.com.keelbase.runtime.audit.AuditService;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.provider.Ai1ProviderConnectRespVO;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.provider.Ai1ProviderPageReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.provider.Ai1ProviderSaveReqVO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.model.Ai1ProviderDO;
import cn.iocoder.yudao.module.ai1.dal.mysql.model.Ai1ProviderMapper;
import cn.iocoder.yudao.module.ai1.harness.audit.Ai1ConnectAudit;
import cn.iocoder.yudao.module.ai1.harness.llm.Ai1LlmModelFactory;
import cn.iocoder.yudao.module.ai1.harness.model.Ai1ProviderTool;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.ai1.enums.Ai1ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.ai1.enums.LogRecordConstants.*;
import static cn.iocoder.yudao.module.ai1.util.Ai1Utils.parseHeaders;
import static cn.iocoder.yudao.module.ai1.util.Ai1Utils.resolveSpringPlaceholders;

/**
 * AI1 供应商 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
@Slf4j
public class Ai1ProviderServiceImpl implements Ai1ProviderService {

    /**
     * The type word a probe row records for the object it dialled. A readable word, never the table
     * name `ai1_provider`: the key is part of `detail`, the console renders it in the six answers and
     * the CSV export, and an internal name there refuses the whole export.
     *
     * 探测行记下的、它拨向的那条对象的类型词。是**可读的词**、不是表名 `ai1_provider`：这个键属于
     * `detail`，控制台会把它画进六问与 CSV 导出，那里出现内部名会让**整份导出**被拒。
     */
    static final String AUDIT_OBJECT_KIND = "AI provider connection";

    @Resource
    private Ai1ProviderMapper providerMapper;

    @Resource
    @Lazy // 延迟加载，避免循环依赖
    private Ai1ModelService modelService;

    @Resource
    private Ai1LlmModelFactory llmModelFactory;

    @Resource
    private Ai1ProviderTool providerTool;

    @Resource
    private AuditService auditService;

    @Override
    @LogRecord(type = AI1_PROVIDER_TYPE, subType = AI1_PROVIDER_CREATE_SUB_TYPE,
            bizNo = "{{#newId}}", success = AI1_PROVIDER_CREATE_SUCCESS)
    public Long createProvider(Ai1ProviderSaveReqVO createReqVO) {
        Ai1ProviderDO provider = BeanUtils.toBean(createReqVO, Ai1ProviderDO.class);
        providerMapper.insert(provider);
        LogRecordContext.putVariable("newId", provider.getId());
        return provider.getId();
    }

    @Override
    @LogRecord(type = AI1_PROVIDER_TYPE, subType = AI1_PROVIDER_UPDATE_SUB_TYPE,
            bizNo = "{{#updateReqVO.id}}", success = AI1_PROVIDER_UPDATE_SUCCESS)
    public void updateProvider(Ai1ProviderSaveReqVO updateReqVO) {
        // 1. 校验存在
        validateProviderExists(updateReqVO.getId());
        // 审计只记密钥是否重新设置，不记密钥本身
        // The audit records whether the key was reset, never the key itself.
        LogRecordContext.putVariable("apiKeyAction",
                StrUtil.isBlank(updateReqVO.getApiKey()) ? "未修改" : "已重新设置");

        // 2. 更新：API 密钥为空时置为 null，由 updateById 跳过该字段，保持原密钥
        Ai1ProviderDO updateObj = BeanUtils.toBean(updateReqVO, Ai1ProviderDO.class);
        if (StrUtil.isBlank(updateObj.getApiKey())) {
            updateObj.setApiKey(null);
        }
        providerMapper.updateById(updateObj);

        // 3. 地址、密钥、Header、状态可能变化，失效本节点已缓存的模型实例
        llmModelFactory.evictByProviderId(updateReqVO.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @LogRecord(type = AI1_PROVIDER_TYPE, subType = AI1_PROVIDER_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = AI1_PROVIDER_DELETE_SUCCESS)
    public void deleteProvider(Long id) {
        Ai1ProviderDO provider = validateProviderExists(id);
        LogRecordContext.putVariable("providerName", provider.getName());
        deleteProviderListByIds(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @LogRecord(type = AI1_PROVIDER_TYPE, subType = AI1_PROVIDER_DELETE_LIST_SUB_TYPE,
            bizNo = "{{#ids[0]}}", success = AI1_PROVIDER_DELETE_LIST_SUCCESS)
    public void deleteProviderListByIds(List<Long> ids) {
        // 1. 校验存在；其下存在模型时禁止删除
        ids.forEach(this::validateProviderExists);
        if (modelService.getModelCountByProviderIds(ids) > 0) {
            throw exception(PROVIDER_HAS_MODEL);
        }

        // 2. 删除
        providerMapper.deleteByIds(ids);

        // 3. 失效本节点已缓存的模型实例
        ids.forEach(llmModelFactory::evictByProviderId);
    }

    @Override
    public Ai1ProviderDO getProvider(Long id) {
        return providerMapper.selectById(id);
    }

    @Override
    public Ai1ProviderDO validateProviderExists(Long id) {
        Ai1ProviderDO provider = providerMapper.selectById(id);
        if (provider == null) {
            throw exception(PROVIDER_NOT_EXISTS);
        }
        return provider;
    }

    @Override
    public PageResult<Ai1ProviderDO> getProviderPage(Ai1ProviderPageReqVO pageReqVO) {
        return providerMapper.selectPage(pageReqVO);
    }

    @Override
    public List<Ai1ProviderDO> getProviderListByStatus(Integer status) {
        return providerMapper.selectListByStatus(status);
    }

    @Override
    public List<Ai1ProviderDO> getProviderList(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return providerMapper.selectByIds(ids);
    }

    /**
     * Test one provider endpoint, leaving one row on the host's audit chain for every attempt.
     *
     * <p>Same reasoning as the MCP probe: the row is written here rather than in the controller, so any
     * caller leaves the same trail; a failing row is not a failed request, and an audit that cannot be
     * written only reaches the log. The action is {@link Ai1ConnectAudit#ACTION}, one word from the
     * contract's closed vocabulary, and `detail` starts by saying this was a connectivity test. The
     * sentence ends with a typed key (` · object AI provider connection #12`).
     *
     * 测试一个供应商端点，每一次尝试都在宿主的审计链上留一行。
     *
     * <p>理由与 MCP 探测相同：行写在 service、不写在 controller，于是任何调用方都留下同一条痕迹；
     * 失败的行不等于失败的请求，写不进审计只记日志。动作取 {@link Ai1ConnectAudit#ACTION}
     * （契约闭词表里语义最近的一个），`detail` 开头明说这是一次连通测试；句末带带类型的对象键。
     */
    @Override
    public Ai1ProviderConnectRespVO testProviderConnect(Long id) {
        Ai1ProviderDO provider = validateProviderExists(id);
        long startTime = System.currentTimeMillis();
        Ai1ProviderConnectRespVO result;
        try {
            // 连通测试：调用前解析 ${ENV} 占位符，库中的原文不改
            result = providerTool.testConnect(resolveSpringPlaceholders(provider.getBaseUrl()),
                    resolveSpringPlaceholders(provider.getApiKey()),
                    parseHeaders(resolveSpringPlaceholders(provider.getHeaders())));
        } catch (RuntimeException e) {
            // A call that never got an answer still reached out; an exception must not erase that.
            // 没答上来的一次调用也已经伸了手；异常不能把这件事抹掉。
            recordConnectAudit(provider, false, System.currentTimeMillis() - startTime,
                    Ai1ConnectAudit.errorCategory(e), e.getMessage());
            throw e;
        }
        boolean connectable = Boolean.TRUE.equals(result.getConnectable());
        long elapsedMs = result.getElapsedMs() != null
                ? result.getElapsedMs() : System.currentTimeMillis() - startTime;
        recordConnectAudit(provider, connectable, elapsedMs,
                connectable ? "none" : Ai1ConnectAudit.errorCategory(result.getMessage()),
                connectable ? null : result.getMessage());
        return result;
    }

    private void recordConnectAudit(Ai1ProviderDO provider, boolean connectable, long elapsedMs,
                                    String errorCategory, String message) {
        // The side channel: a malformed stored config or an unreachable audit table must not turn into
        // the endpoint's answer.
        // 旁路：存坏的配置或连不上的审计表，都不能变成端点给出的答案。
        try {
            // `analyze` is the contract's nearest existing word, so the row says here, in so many
            // words, that this was a connectivity test.
            // `analyze` 是契约里语义最近的既有词，于是这一行在这里明说它是一次连通测试。
            String detail = "provider connectivity test id=" + provider.getId()
                    + " name=" + provider.getName()
                    + " target=" + targetOf(provider)
                    + " result=" + (connectable ? "ok" : "failed")
                    + " elapsedMs=" + elapsedMs
                    + " error=" + errorCategory
                    + (StrUtil.isBlank(message) ? "" : " message=" + Ai1ConnectAudit.clip(message))
                    // The typed object key goes last, so the reader can take it off the sentence
                    // without guessing: a test produces no ledger row, and this is the only place the
                    // row says which object it was about.
                    // 带类型的对象键放在最后，读面才能不猜地从这句话上取下来：测试不产生台账行，这一行说得出
                    // 它是关于哪条对象，靠的就是这里。
                    + " · object " + AUDIT_OBJECT_KIND + " #" + provider.getId();
            Long caller = SecurityFrameworkUtils.getLoginUserId();
            auditService.append(Ai1ConnectAudit.ACTION,
                    caller == null ? Ai1ConnectAudit.NO_IDENTITY : String.valueOf(caller),
                    detail, !connectable, null, null);
        } catch (RuntimeException e) {
            log.warn("[testProviderConnect][provider({}) 审计行写入失败]", provider.getId(), e);
        }
    }

    /**
     * Where the test dialled: the host (with its port) of the base URL. Credentials, paths and query
     * strings stay out. A URL written with ${ENV} placeholders is not a URI, so the segment between
     * the scheme and the first slash is named instead — the placeholder's name, never the resolved
     * value.
     *
     * 测试拨向哪里：base URL 的 host（有端口就连端口）。凭据、路径与查询串都不进这一行。写成 ${ENV}
     * 占位符的地址不是 URI，故改为点名 scheme 与第一个斜杠之间的那一段 —— 占位符的名字，绝不是解析后的值。
     */
    private static String targetOf(Ai1ProviderDO provider) {
        String url = provider.getBaseUrl();
        if (StrUtil.isBlank(url)) {
            return "unknown";
        }
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            if (StrUtil.isNotBlank(host)) {
                return uri.getPort() > 0 ? host + ":" + uri.getPort() : host;
            }
        } catch (IllegalArgumentException ignored) {
            // Placeholders are not URIs; fall through to the scheme-relative segment.
        }
        int schemeEnd = url.indexOf("://");
        String rest = schemeEnd >= 0 ? url.substring(schemeEnd + 3) : url;
        int slash = rest.indexOf('/');
        String hostish = slash >= 0 ? rest.substring(0, slash) : rest;
        int at = hostish.lastIndexOf('@');
        if (at >= 0) {
            hostish = hostish.substring(at + 1);
        }
        return StrUtil.isBlank(hostish) ? "unknown" : Ai1ConnectAudit.clip(hostish);
    }

}
