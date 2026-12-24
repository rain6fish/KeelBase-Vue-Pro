package cn.iocoder.yudao.module.system.service.mail;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.mail.vo.template.MailTemplateSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for the mail-template write endpoints: asserts real rows in
 * {@code system_operate_log} and that template content stays out of the action.
 *
 * 邮件模板写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，且模板正文不进 action。
 */
@Import({MailTemplateServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class MailTemplateServiceImplAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final String SECRET_CONTENT = "SECRET-TEMPLATE-CONTENT";

    @Resource
    private MailTemplateServiceImpl mailTemplateService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndDeleteListTemplate_writeTwoAuditRows() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 创建模板，再批量删除
        Long templateId = mailTemplateService.createMailTemplate(new MailTemplateSaveReqVO()
                .setName("订单通知").setCode("order-notify").setAccountId(1L)
                .setStatus(CommonStatusEnum.ENABLE.getStatus())
                .setTitle("订单通知").setContent(SECRET_CONTENT));
        mailTemplateService.deleteMailTemplateList(List.of(templateId));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        rows.forEach(row -> {
            assertEquals("SYSTEM 邮件模板", row.getType());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
            // 模板正文一律不进 action
            assertFalse(row.getAction().contains(SECRET_CONTENT), "action 不得含模板正文: " + row.getAction());
        });
        OperateLogDO createRow = rows.stream()
                .filter(row -> "创建邮件模板".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals(templateId, createRow.getBizId());
        assertTrue(createRow.getAction().contains("订单通知"));
        assertTrue(createRow.getAction().contains("order-notify"));
        OperateLogDO deleteRow = rows.stream()
                .filter(row -> "批量删除邮件模板".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals(templateId, deleteRow.getBizId());
        assertTrue(deleteRow.getAction().contains("1 个"));
    }

}
