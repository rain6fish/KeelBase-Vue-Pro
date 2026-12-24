package cn.iocoder.yudao.module.member.service.user;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.controller.app.user.vo.AppMemberUserUpdateMobileReqVO;
import cn.iocoder.yudao.module.member.controller.app.user.vo.AppMemberUserUpdatePasswordReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.mq.producer.user.MemberUserProducer;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.sms.SmsCodeApi;
import cn.iocoder.yudao.module.system.api.social.SocialClientApi;
import cn.iocoder.yudao.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Member account-security audit behaviour test: reads the actual rows in {@code system_operate_log} for
 * mobile rebinding and password change, proving the new password and the full mobile never reach the action.
 *
 * 会员账号安全（换绑手机、修改密码）的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 断言新密码与完整手机号不进入 action。
 */
@Import({MemberUserServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class MemberUserSecurityAuditTest extends BaseDbUnitTest {

    private static final Long MEMBER_USER_ID = 1024L;

    @Resource
    private MemberUserService memberUserService;

    @Resource
    private MemberUserMapper memberUserMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @Resource
    private DataSource dataSource;

    // 测试建表脚本暂缺 register_terminal 列（生产表有），这里局部补齐，避免改他人正在编辑的共享脚本
    @BeforeEach
    public void ensureRegisterTerminalColumn() throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE member_user ADD COLUMN IF NOT EXISTS register_terminal int NULL");
        }
    }

    @MockitoBean
    private SmsCodeApi smsCodeApi;
    @MockitoBean
    private SocialClientApi socialClientApi;
    @MockitoBean
    private OAuth2TokenCommonApi oauth2TokenApi;
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private MemberUserProducer memberUserProducer;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateMobileAndPassword_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(MEMBER_USER_ID);
        loginUser.setUserType(UserTypeEnum.MEMBER.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        // 准备会员
        MemberUserDO user = MemberUserDO.builder().mobile("13800001111").nickname("会员甲")
                .status(CommonStatusEnum.ENABLE.getStatus()).registerIp("127.0.0.1").build();
        memberUserMapper.insert(user);

        // 调用换绑手机与修改密码
        memberUserService.updateUserMobile(user.getId(), new AppMemberUserUpdateMobileReqVO()
                .setCode("1234").setMobile("13900002222"));
        memberUserService.updateUserPassword(user.getId(), new AppMemberUserUpdatePasswordReqVO()
                .setCode("1234").setPassword("NewPass!2024"));

        // 断言 system_operate_log 落了两行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        OperateLogDO mobileRow = rows.stream()
                .filter(row -> "会员修改绑定手机".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals("MEMBER 账号安全", mobileRow.getType());
        assertEquals(user.getId(), mobileRow.getBizId());
        assertEquals(MEMBER_USER_ID, mobileRow.getUserId());
        assertTrue(mobileRow.getAction().contains("尾号 2222"));
        assertFalse(mobileRow.getAction().contains("13900002222"));

        OperateLogDO passwordRow = rows.stream()
                .filter(row -> "会员修改登录密码".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals(user.getId(), passwordRow.getBizId());
        assertTrue(passwordRow.getAction().contains("登录密码"));
        assertFalse(passwordRow.getAction().contains("NewPass!2024"));
    }

}
