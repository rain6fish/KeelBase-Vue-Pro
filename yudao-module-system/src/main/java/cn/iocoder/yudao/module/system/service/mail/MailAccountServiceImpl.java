package cn.iocoder.yudao.module.system.service.mail;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.system.controller.admin.mail.vo.account.MailAccountPageReqVO;
import cn.iocoder.yudao.module.system.controller.admin.mail.vo.account.MailAccountSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.mail.MailAccountDO;
import cn.iocoder.yudao.module.system.dal.mysql.mail.MailAccountMapper;
import cn.iocoder.yudao.module.system.dal.redis.RedisKeyConstants;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.system.enums.ErrorCodeConstants.MAIL_ACCOUNT_NOT_EXISTS;
import static cn.iocoder.yudao.module.system.enums.ErrorCodeConstants.MAIL_ACCOUNT_RELATE_TEMPLATE_EXISTS;
import static cn.iocoder.yudao.module.system.enums.LogRecordConstants.*;

/**
 * 邮箱账号 Service 实现类
 *
 * @author wangjingyi
 * @since 2022-03-21
 */
@Service
@Validated
@Slf4j
public class MailAccountServiceImpl implements MailAccountService {

    @Resource
    private MailAccountMapper mailAccountMapper;

    @Resource
    private MailTemplateService mailTemplateService;

    @Override
    @LogRecord(type = SYSTEM_MAIL_ACCOUNT_TYPE, subType = SYSTEM_MAIL_ACCOUNT_CREATE_SUB_TYPE,
            bizNo = "{{#account.id}}", success = SYSTEM_MAIL_ACCOUNT_CREATE_SUCCESS)
    public Long createMailAccount(MailAccountSaveReqVO createReqVO) {
        MailAccountDO account = BeanUtils.toBean(createReqVO, MailAccountDO.class);
        mailAccountMapper.insert(account);
        LogRecordContext.putVariable("account", account);
        return account.getId();
    }

    @Override
    @CacheEvict(value = RedisKeyConstants.MAIL_ACCOUNT, key = "#updateReqVO.id")
    @LogRecord(type = SYSTEM_MAIL_ACCOUNT_TYPE, subType = SYSTEM_MAIL_ACCOUNT_UPDATE_SUB_TYPE,
            bizNo = "{{#updateReqVO.id}}", success = SYSTEM_MAIL_ACCOUNT_UPDATE_SUCCESS)
    public void updateMailAccount(MailAccountSaveReqVO updateReqVO) {
        // 校验是否存在
        MailAccountDO oldAccount = validateMailAccountExists(updateReqVO.getId());

        // 更新
        MailAccountDO updateObj = BeanUtils.toBean(updateReqVO, MailAccountDO.class);
        mailAccountMapper.updateById(updateObj);
        // 审计只记口令是否变更，绝不记录口令原文
        LogRecordContext.putVariable("credentialChangeText",
                Objects.equals(oldAccount.getPassword(), updateReqVO.getPassword()) ? "口令未修改" : "口令已更新");
    }

    @Override
    @CacheEvict(value = RedisKeyConstants.MAIL_ACCOUNT, key = "#id")
    @LogRecord(type = SYSTEM_MAIL_ACCOUNT_TYPE, subType = SYSTEM_MAIL_ACCOUNT_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = SYSTEM_MAIL_ACCOUNT_DELETE_SUCCESS)
    public void deleteMailAccount(Long id) {
        // 校验是否存在账号
        MailAccountDO account = validateMailAccountExists(id);
        // 校验是否存在关联模版
        if (mailTemplateService.getMailTemplateCountByAccountId(id) > 0) {
            throw exception(MAIL_ACCOUNT_RELATE_TEMPLATE_EXISTS);
        }

        // 删除
        mailAccountMapper.deleteById(id);
        LogRecordContext.putVariable("account", account);
    }

    @Override
    @CacheEvict(value = RedisKeyConstants.MAIL_ACCOUNT,
            allEntries = true) // allEntries 清空所有缓存，因为 Spring Cache 不支持按照 ids 批量删除
    @LogRecord(type = SYSTEM_MAIL_ACCOUNT_TYPE, subType = SYSTEM_MAIL_ACCOUNT_DELETE_LIST_SUB_TYPE,
            bizNo = "{{#ids[0]}}", success = SYSTEM_MAIL_ACCOUNT_DELETE_LIST_SUCCESS)
    public void deleteMailAccountList(List<Long> ids) {
        // 1. 校验是否存在关联模版
        for (Long id : ids) {
            if (mailTemplateService.getMailTemplateCountByAccountId(id) > 0) {
                throw exception(MAIL_ACCOUNT_RELATE_TEMPLATE_EXISTS);
            }
        }

        // 2. 批量删除
        mailAccountMapper.deleteByIds(ids);
    }

    private MailAccountDO validateMailAccountExists(Long id) {
        MailAccountDO account = mailAccountMapper.selectById(id);
        if (account == null) {
            throw exception(MAIL_ACCOUNT_NOT_EXISTS);
        }
        return account;
    }

    @Override
    public MailAccountDO getMailAccount(Long id) {
        return mailAccountMapper.selectById(id);
    }

    @Override
    @Cacheable(value = RedisKeyConstants.MAIL_ACCOUNT, key = "#id", unless = "#result == null")
    public MailAccountDO getMailAccountFromCache(Long id) {
        return getMailAccount(id);
    }

    @Override
    public PageResult<MailAccountDO> getMailAccountPage(MailAccountPageReqVO pageReqVO) {
        return mailAccountMapper.selectPage(pageReqVO);
    }

    @Override
    public List<MailAccountDO> getMailAccountList() {
        return mailAccountMapper.selectList();
    }

}
