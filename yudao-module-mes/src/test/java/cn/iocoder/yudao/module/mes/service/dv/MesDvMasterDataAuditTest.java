package cn.iocoder.yudao.module.mes.service.dv;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.dv.checkplan.vo.MesDvCheckPlanSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.dv.machinery.vo.type.MesDvMachineryTypeSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.dv.subject.vo.MesDvSubjectSaveReqVO;
import cn.iocoder.yudao.module.mes.service.dv.checkplan.MesDvCheckPlanMachineryService;
import cn.iocoder.yudao.module.mes.service.dv.checkplan.MesDvCheckPlanServiceImpl;
import cn.iocoder.yudao.module.mes.service.dv.checkplan.MesDvCheckPlanSubjectService;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryService;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryTypeServiceImpl;
import cn.iocoder.yudao.module.mes.service.dv.subject.MesDvSubjectServiceImpl;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Dv master-data audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on subjects, machinery types and check plans really persist.
 *
 * 设备域主数据业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明点检保养项目、设备类型与点检保养方案上的 {@code @LogRecord} 真的落库。
 */
@Import({MesDvCheckPlanServiceImpl.class, MesDvMachineryTypeServiceImpl.class, MesDvSubjectServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesDvMasterDataAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesDvCheckPlanServiceImpl checkPlanService;

    @Resource
    private MesDvMachineryTypeServiceImpl machineryTypeService;

    @Resource
    private MesDvSubjectServiceImpl subjectService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesDvCheckPlanMachineryService checkPlanMachineryService;
    @MockitoBean
    private MesDvCheckPlanSubjectService checkPlanSubjectService;
    @MockitoBean
    private MesDvMachineryService machineryService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateSubject_writesOneAuditRow() {
        login();

        MesDvSubjectSaveReqVO reqVO = new MesDvSubjectSaveReqVO();
        reqVO.setCode("S-" + System.nanoTime());
        reqVO.setName("项目");
        Long subjectId = subjectService.createSubject(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 点检保养项目", row.getType());
        assertEquals("创建点检保养项目", row.getSubType());
        assertEquals(subjectId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(subjectId)));
    }

    @Test
    public void testCreateMachineryType_writesOneAuditRow() {
        login();

        MesDvMachineryTypeSaveReqVO reqVO = new MesDvMachineryTypeSaveReqVO();
        reqVO.setCode("MT-" + System.nanoTime());
        reqVO.setName("设备类型");
        Long typeId = machineryTypeService.createMachineryType(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 设备类型", row.getType());
        assertEquals("创建设备类型", row.getSubType());
        assertEquals(typeId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateAndEnableCheckPlan_writesTwoAuditRows() {
        login();
        when(checkPlanMachineryService.getCheckPlanMachineryCountByPlanId(anyLong())).thenReturn(1L);
        when(checkPlanSubjectService.getCheckPlanSubjectCountByPlanId(anyLong())).thenReturn(1L);

        MesDvCheckPlanSaveReqVO reqVO = new MesDvCheckPlanSaveReqVO();
        reqVO.setCode("CP-" + System.nanoTime());
        reqVO.setName("点检方案");
        Long planId = checkPlanService.createCheckPlan(reqVO);
        checkPlanService.enableCheckPlan(planId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        OperateLogDO createRow = rows.stream().filter(r -> "创建点检保养方案".equals(r.getSubType())).findFirst().orElseThrow();
        assertEquals("MES 点检保养方案", createRow.getType());
        assertEquals(planId, createRow.getBizId());
        assertEquals(LOGIN_USER_ID, createRow.getUserId());
        OperateLogDO enableRow = rows.stream().filter(r -> "启用点检保养方案".equals(r.getSubType())).findFirst().orElseThrow();
        assertEquals(planId, enableRow.getBizId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
