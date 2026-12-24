package cn.iocoder.yudao.module.ai1.service.model;

import cn.com.keelbase.runtime.audit.AuditChainHead;
import cn.com.keelbase.runtime.audit.AuditChainHeadRepository;
import cn.com.keelbase.runtime.audit.AuditLog;
import cn.com.keelbase.runtime.audit.AuditLogRepository;
import cn.com.keelbase.runtime.audit.AuditService;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.provider.Ai1ProviderConnectRespVO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.model.Ai1ProviderDO;
import cn.iocoder.yudao.module.ai1.dal.mysql.model.Ai1ProviderMapper;
import cn.iocoder.yudao.module.ai1.harness.llm.Ai1LlmModelFactory;
import cn.iocoder.yudao.module.ai1.harness.model.Ai1ProviderTool;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.ConnectException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pins the provider probe's audit row: the frozen action word, the readable detail that says what the
 * act really was, the typed object key at the end, and the "no identity" sentinel when nobody is logged
 * in. The MCP probe writes the same shape; the two share {@link cn.iocoder.yudao.module.ai1.harness.audit.Ai1ConnectAudit}.
 *
 * 钉住供应商探测的审计行：冻结的动作词、说明真实动作的可读 detail、句末带类型的对象键，以及无人登录时的
 * 「没有身份」哨兵。MCP 探测写的是同一形状；两者共用 {@code Ai1ConnectAudit}。
 */
@Import(Ai1ProviderServiceImpl.class)
public class Ai1ProviderConnectAuditTest extends BaseDbUnitTest {

    /** `audit-payload` v4's closed `action` enum, copied from the contract snapshot in KeelBase4J. */
    /** `audit-payload` v4 的 `action` 闭枚举，逐字取自 KeelBase4J 的契约快照。 */
    private static final java.util.Set<String> CONTRACT_ACTIONS = java.util.Set.of(
            "chat", "tool_call", "navigate", "error", "login", "plan", "analyze", "knowledge",
            "delegate", "tool_confirmation", "flow_node", "content_blocked", "effect_revoke",
            "audit_review", "claim_release");

    @Resource
    private Ai1ProviderServiceImpl providerService;

    @Resource
    private Ai1ProviderMapper providerMapper;

    @MockitoBean
    private Ai1ModelService modelService;
    @MockitoBean
    private Ai1LlmModelFactory llmModelFactory;
    @MockitoBean
    private Ai1ProviderTool providerTool;
    @MockitoBean
    private AuditService auditService;

    @AfterEach
    public void restoreAuditService() {
        // The audit tests swap in a real AuditService; the context is shared, so put the mock back.
        // 审计测试会换进真的 AuditService；上下文是共享的，测试完把 mock 放回。
        ReflectionTestUtils.setField(providerService, "auditService", auditService);
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testTestProviderConnect_successWritesReadableAuditRow() {
        // mock 数据
        Ai1ProviderDO provider = randomProvider("本地模型", "http://127.0.0.1:8081/v1");
        when(providerTool.testConnect(any(), any(), any())).thenReturn(new Ai1ProviderConnectRespVO()
                .setConnectable(true).setHttpCode(200).setElapsedMs(37L).setMessage("连接成功"));
        AuditLogRepository logRepository = installRealAuditService();
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null));

        // 调用
        Ai1ProviderConnectRespVO result = providerService.testProviderConnect(provider.getId());

        // 断言：端点照常作答，链上多出一行可读的审计
        assertTrue(result.getConnectable());
        AuditLog row = captureSavedRow(logRepository);
        assertTrue(CONTRACT_ACTIONS.contains(row.getAction()),
                () -> "action '" + row.getAction() + "' is outside the contract's closed enum");
        assertEquals("analyze", row.getAction());
        assertEquals("1024", row.getUserId());
        assertFalse(row.isError());
        assertNull(row.getOutcome());
        assertNull(row.getTool());
        // The word is the contract's nearest existing one; the sentence itself says what the probe was.
        // 动作词是契约里语义最近的既有词；句子本身说明了这是一次什么探测。
        assertTrue(row.getDetail().startsWith("provider connectivity test "));
        assertTrue(row.getDetail().contains("id=" + provider.getId()));
        assertTrue(row.getDetail().contains("name=本地模型"));
        assertTrue(row.getDetail().contains("target=127.0.0.1:8081"));
        assertTrue(row.getDetail().contains("result=ok"));
        assertTrue(row.getDetail().contains("elapsedMs=37"));
        assertTrue(row.getDetail().contains("error=none"));
        // The typed object key is last and readable: the console draws it, so the table name must not
        // be there.
        // 带类型的对象键在句末、是可读的词：控制台会画它，故不能是表名。
        assertTrue(row.getDetail().endsWith(" · object AI provider connection #" + provider.getId()));
        assertFalse(row.getDetail().contains("ai1_provider"));
        assertNotNull(row.getHash());
    }

    @Test
    public void testTestProviderConnect_failureWritesErrorAuditRowWithoutIdentity() {
        // mock 数据
        Ai1ProviderDO provider = randomProvider("远端模型", "http://10.0.0.9:9090/v1");
        when(providerTool.testConnect(any(), any(), any())).thenReturn(new Ai1ProviderConnectRespVO()
                .setConnectable(false).setElapsedMs(88L).setMessage("Connection refused"));
        AuditLogRepository logRepository = installRealAuditService();

        // 调用：没有登录用户，调用人落成与运行时一致的「没有身份」哨兵
        providerService.testProviderConnect(provider.getId());

        // 断言
        AuditLog row = captureSavedRow(logRepository);
        assertEquals("analyze", row.getAction());
        assertEquals("0", row.getUserId());
        assertTrue(row.isError());
        assertNull(row.getOutcome());
        assertTrue(row.getDetail().startsWith("provider connectivity test id=" + provider.getId()));
        assertTrue(row.getDetail().contains("result=failed"));
        assertTrue(row.getDetail().contains("error=connect"));
        assertTrue(row.getDetail().contains("message=Connection refused"));
        assertTrue(row.getDetail().endsWith(" · object AI provider connection #" + provider.getId()));
    }

    @Test
    public void testTestProviderConnect_throwingProbeStillLeavesARowAndRethrows() {
        // mock 数据
        Ai1ProviderDO provider = randomProvider("断裂的模型", "http://10.0.0.10:9090/v1");
        when(providerTool.testConnect(any(), any(), any()))
                .thenThrow(new RuntimeException("connect failed", new ConnectException("Connection refused")));
        AuditLogRepository logRepository = installRealAuditService();

        // 调用：异常必须原样抛给调用方，但「伸了手」这件事仍要留痕
        assertThrows(RuntimeException.class, () -> providerService.testProviderConnect(provider.getId()));

        // 断言
        AuditLog row = captureSavedRow(logRepository);
        assertEquals("analyze", row.getAction());
        assertEquals("0", row.getUserId());
        assertTrue(row.isError());
        assertTrue(row.getDetail().contains("result=failed"));
        assertTrue(row.getDetail().contains("error=connect"));
        assertTrue(row.getDetail().endsWith(" · object AI provider connection #" + provider.getId()));
    }

    @Test
    public void testTargetOf_namesTheHostAndNeverTheCredentialsOrResolvedValue() {
        assertEquals("127.0.0.1:8081", targetOf(randomProvider("a", "http://127.0.0.1:8081/v1")));
        assertEquals("api.example.com", targetOf(randomProvider("b", "https://api.example.com/v1?key=secret")));
        assertEquals("unknown", targetOf(randomProvider("c", " ")));
        // A placeholder is not a URI: the segment's name is what the row says, never the resolved value.
        // 占位符不是 URI：行里只说那一段的名字，绝不说解析后的值。
        assertEquals("${OPENAI_BASE_URL}", targetOf(randomProvider("d", "https://${OPENAI_BASE_URL}/v1")));
        // User info never survives into the row.
        // 地址里的用户信息永远不进这一行。
        assertEquals("example.com", targetOf(randomProvider("e", "https://user:pass@example.com/v1")));
    }

    // ========== 辅助 ==========

    private static String targetOf(Ai1ProviderDO provider) {
        return ReflectionTestUtils.invokeMethod(Ai1ProviderServiceImpl.class, "targetOf", provider);
    }

    private Ai1ProviderDO randomProvider(String name, String baseUrl) {
        Ai1ProviderDO provider = new Ai1ProviderDO()
                .setName(name).setBaseUrl(baseUrl)
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        providerMapper.insert(provider);
        return provider;
    }

    private AuditLogRepository installRealAuditService() {
        AuditLogRepository logRepository = mock(AuditLogRepository.class);
        when(logRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(logRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AuditChainHeadRepository heads = mock(AuditChainHeadRepository.class);
        when(heads.lockById(AuditChainHead.SINGLETON))
                .thenReturn(Optional.of(new AuditChainHead(AuditChainHead.SINGLETON)));
        GovernancePolicyStore policy = mock(GovernancePolicyStore.class);
        when(policy.granularity()).thenReturn("write");
        ReflectionTestUtils.setField(providerService, "auditService",
                new AuditService(logRepository, heads, policy, "test-chain-key"));
        return logRepository;
    }

    private static AuditLog captureSavedRow(AuditLogRepository logRepository) {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(logRepository).save(captor.capture());
        return captor.getValue();
    }

}
