package cn.iocoder.yudao.module.oa.service.meetingroom;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.meetingroom.vo.room.OaMeetingRoomSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.meetingroom.OaMeetingRoomMapper;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomBookingScopeEnum;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomStatusEnum;
import cn.iocoder.yudao.module.system.api.dict.DictDataApi;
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
 * OA meeting-room create audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 会议室创建端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaMeetingRoomServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaMeetingRoomAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final String SECRET_REMARK = "SECRET-ROOM-REMARK";

    @Resource
    private OaMeetingRoomService meetingRoomService;

    @Resource
    private OaMeetingRoomMapper meetingRoomMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaMeetingRoomBookingService meetingRoomBookingService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DictDataApi dictDataApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateMeetingRoom_writesOneAuditRowWithoutRemark() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 创建会议室：备注是长文本，不得进 action
        OaMeetingRoomSaveReqVO reqVO = new OaMeetingRoomSaveReqVO().setName("101 项目讨论室")
                .setLocation("办公楼一层 101").setType(1).setManagerUserId(1L)
                .setStatus(OaMeetingRoomStatusEnum.NORMAL.getStatus()).setSeatCount(8)
                .setEquipments(List.of()).setAllowBooking(true).setNeedApproval(false)
                .setBookingScope(OaMeetingRoomBookingScopeEnum.ALL.getScope())
                .setBookingUserIds(List.of()).setSort(1).setRemark(SECRET_REMARK)
                .setFileUrls(List.of());
        Long roomId = meetingRoomService.createMeetingRoom(reqVO);

        // 断言 system_operate_log 真的落了一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("OA 会议室", row.getType());
        assertEquals("创建会议室", row.getSubType());
        assertEquals(roomId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("101 项目讨论室"));
        assertTrue(row.getAction().contains("坐席 8"));
        // 备注一律不进 action
        assertFalse(row.getAction().contains(SECRET_REMARK));
    }

}
