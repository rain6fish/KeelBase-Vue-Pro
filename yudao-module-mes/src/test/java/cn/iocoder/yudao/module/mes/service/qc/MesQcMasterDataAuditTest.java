package cn.iocoder.yudao.module.mes.service.qc;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.qc.defect.vo.MesQcDefectSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.qc.indicator.vo.MesQcIndicatorSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.qc.template.vo.MesQcTemplateSaveReqVO;
import cn.iocoder.yudao.module.mes.service.qc.defect.MesQcDefectServiceImpl;
import cn.iocoder.yudao.module.mes.service.qc.indicator.MesQcIndicatorServiceImpl;
import cn.iocoder.yudao.module.mes.service.qc.template.MesQcTemplateServiceImpl;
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

/**
 * Qc master-data audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on defects, indicators and templates really persist.
 *
 * 质量域主数据业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明缺陷类型、质检指标与质检方案上的 {@code @LogRecord} 真的落库。
 */
@Import({MesQcDefectServiceImpl.class, MesQcIndicatorServiceImpl.class, MesQcTemplateServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesQcMasterDataAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesQcDefectServiceImpl defectService;

    @Resource
    private MesQcIndicatorServiceImpl indicatorService;

    @Resource
    private MesQcTemplateServiceImpl templateService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private cn.iocoder.yudao.module.mes.service.qc.template.MesQcTemplateIndicatorService templateIndicatorService;
    @MockitoBean
    private cn.iocoder.yudao.module.mes.service.qc.defectrecord.MesQcDefectRecordService defectRecordService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateDefect_writesOneAuditRow() {
        login();

        MesQcDefectSaveReqVO reqVO = new MesQcDefectSaveReqVO();
        reqVO.setCode("D-" + System.nanoTime());
        reqVO.setName("缺陷");
        Long defectId = defectService.createDefect(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 缺陷类型", row.getType());
        assertEquals("创建缺陷类型", row.getSubType());
        assertEquals(defectId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(defectId)));
    }

    @Test
    public void testCreateIndicator_writesOneAuditRow() {
        login();

        MesQcIndicatorSaveReqVO reqVO = new MesQcIndicatorSaveReqVO();
        reqVO.setCode("I-" + System.nanoTime());
        reqVO.setName("指标");
        Long indicatorId = indicatorService.createIndicator(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 质检指标", row.getType());
        assertEquals("创建质检指标", row.getSubType());
        assertEquals(indicatorId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateTemplate_writesOneAuditRow() {
        login();

        MesQcTemplateSaveReqVO reqVO = new MesQcTemplateSaveReqVO();
        reqVO.setCode("T-" + System.nanoTime());
        reqVO.setName("方案");
        Long templateId = templateService.createTemplate(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 质检方案", row.getType());
        assertEquals("创建质检方案", row.getSubType());
        assertEquals(templateId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
