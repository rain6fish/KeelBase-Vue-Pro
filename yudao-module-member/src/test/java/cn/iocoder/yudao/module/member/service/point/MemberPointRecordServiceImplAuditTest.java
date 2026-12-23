package cn.iocoder.yudao.module.member.service.point;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.dal.dataobject.point.MemberPointRecordDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.point.MemberPointRecordMapper;
import cn.iocoder.yudao.module.member.service.user.MemberUserService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the admin member-point adjustment: asserts real rows in system_operate_log.
 * 管理员调整会员积分的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({MemberPointRecordServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // the test slice has no Boot AopAutoConfiguration / 测试切片没有 Boot 的 AopAutoConfiguration
public class MemberPointRecordServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private MemberPointRecordServiceImpl pointRecordService;

    @Resource
    private MemberPointRecordMapper memberPointRecordMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MemberUserService memberUserService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreatePointRecordByAdmin_writesAuditRow() {
        when(memberUserService.getUser(1L)).thenReturn(new MemberUserDO().setId(1L).setPoint(100));
        when(memberUserService.updateUserPoint(eq(1L), anyInt())).thenReturn(true);
        mockLoginUser();

        pointRecordService.createPointRecordByAdmin(1L, 30, "1024");

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(1L), row.getBizId());
        assertEquals("MEMBER 会员用户", row.getType());
        assertEquals("管理员调整会员积分", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("增加"), "action 应写明方向: " + row.getAction());
        assertTrue(row.getAction().contains("30"), "action 应写明变动值: " + row.getAction());

        List<MemberPointRecordDO> records = memberPointRecordMapper.selectList(null);
        assertEquals(1, records.size());
        assertEquals(30, records.get(0).getPoint());
        assertEquals(130, records.get(0).getTotalPoint());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
