package cn.iocoder.yudao.module.mes.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.cal.holiday.vo.MesCalHolidaySaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.cal.team.vo.MesCalTeamSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.tm.tool.vo.type.MesTmToolTypeSaveReqVO;
import cn.iocoder.yudao.module.mes.service.cal.holiday.MesCalHolidayServiceImpl;
import cn.iocoder.yudao.module.mes.service.cal.team.MesCalTeamMemberService;
import cn.iocoder.yudao.module.mes.service.cal.team.MesCalTeamServiceImpl;
import cn.iocoder.yudao.module.mes.service.cal.team.MesCalTeamShiftService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationToolService;
import cn.iocoder.yudao.module.mes.service.tm.tool.MesTmToolService;
import cn.iocoder.yudao.module.mes.service.tm.tool.MesTmToolTypeServiceImpl;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Calendar and tool audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on teams, holidays and tool types really persist.
 *
 * 排班与工装域业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明班组、假期设置与工装工具类型上的 {@code @LogRecord} 真的落库。
 */
@Import({MesCalTeamServiceImpl.class, MesCalHolidayServiceImpl.class, MesTmToolTypeServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesCalTmAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesCalTeamServiceImpl teamService;

    @Resource
    private MesCalHolidayServiceImpl holidayService;

    @Resource
    private MesTmToolTypeServiceImpl toolTypeService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesCalTeamMemberService teamMemberService;
    @MockitoBean
    private MesCalTeamShiftService teamShiftService;
    @MockitoBean
    private MesTmToolService toolService;
    @MockitoBean
    private MesMdWorkstationToolService workstationToolService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateTeam_writesOneAuditRow() {
        login();

        MesCalTeamSaveReqVO reqVO = new MesCalTeamSaveReqVO();
        reqVO.setCode("TEAM-" + System.nanoTime());
        reqVO.setName("班组");
        Long teamId = teamService.createTeam(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 班组", row.getType());
        assertEquals("创建班组", row.getSubType());
        assertEquals(teamId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(teamId)));
    }

    @Test
    public void testSaveHoliday_writesOneAuditRow() {
        login();

        MesCalHolidaySaveReqVO reqVO = new MesCalHolidaySaveReqVO();
        reqVO.setDay(LocalDateTime.of(2026, 10, 1, 0, 0));
        reqVO.setType(1);
        Long holidayId = holidayService.saveHoliday(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 假期设置", row.getType());
        assertEquals("保存假期设置", row.getSubType());
        assertEquals(holidayId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateToolType_writesOneAuditRow() {
        login();

        MesTmToolTypeSaveReqVO reqVO = new MesTmToolTypeSaveReqVO();
        reqVO.setCode("TT-" + System.nanoTime());
        reqVO.setName("工具类型");
        Long toolTypeId = toolTypeService.createToolType(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 工装工具类型", row.getType());
        assertEquals("创建工具类型", row.getSubType());
        assertEquals(toolTypeId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
