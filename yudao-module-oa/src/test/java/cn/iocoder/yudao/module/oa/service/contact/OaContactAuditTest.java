package cn.iocoder.yudao.module.oa.service.contact;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.contact.vo.OaContactSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.contact.OaContactMapper;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OA contact create and share audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 外部联系人创建与共享端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaContactServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaContactAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final String SECRET_MOBILE = "13900000000";

    @Resource
    private OaContactService contactService;

    @Resource
    private OaContactMapper contactMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaContactCategoryService contactCategoryService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndShareContact_writeTwoAuditRowsWithoutContactDetails() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 创建联系人：手机号属于联系信息，不得进 action
        OaContactSaveReqVO reqVO = new OaContactSaveReqVO().setName("客户张三").setMobile(SECRET_MOBILE);
        Long contactId = contactService.createContact(reqVO, LOGIN_USER_ID);
        // 再共享给两位同事
        contactService.shareContact(contactId, List.of(20L, 30L), LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了两行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        rows.forEach(row -> {
            assertEquals("OA 外部联系人", row.getType());
            assertEquals(contactId, row.getBizId());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        });
        OperateLogDO createRow = rows.stream()
                .filter(row -> "创建外部联系人".equals(row.getSubType())).findFirst().orElseThrow();
        assertTrue(createRow.getAction().contains("客户张三"));
        // 手机号一律不进 action
        assertFalse(createRow.getAction().contains(SECRET_MOBILE));
        OperateLogDO shareRow = rows.stream()
                .filter(row -> "共享外部联系人".equals(row.getSubType())).findFirst().orElseThrow();
        assertTrue(shareRow.getAction().contains("2 位同事"));
    }

}
