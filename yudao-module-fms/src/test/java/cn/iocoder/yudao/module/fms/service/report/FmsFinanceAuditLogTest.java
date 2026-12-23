package cn.iocoder.yudao.module.fms.service.report;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.financeindicator.FmsFinanceIndicatorSaveReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.report.vo.FmsReportFormulaUpdateReqVO;
import cn.iocoder.yudao.module.fms.dal.dataobject.report.balance.FmsBalanceSheetConfigDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.report.balance.FmsBalanceSheetReportDO;
import cn.iocoder.yudao.module.fms.dal.mysql.report.balance.FmsBalanceSheetConfigMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.report.balance.FmsBalanceSheetReportMapper;
import cn.iocoder.yudao.module.fms.service.closing.FmsClosingPeriodService;
import cn.iocoder.yudao.module.fms.service.config.FmsAccountSetService;
import cn.iocoder.yudao.module.fms.service.config.FmsFinanceIndicatorServiceImpl;
import cn.iocoder.yudao.module.fms.service.config.FmsFinanceParameterService;
import cn.iocoder.yudao.module.fms.service.config.FmsInitialBalanceService;
import cn.iocoder.yudao.module.fms.service.config.FmsSubjectService;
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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * FMS 财务口径端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明财务指标与报表公式的 {@code @LogRecord} 真的落库。
 * // FMS audit behaviour test: reads actual rows in system_operate_log for finance indicators and report formulas.
 */
@Import({FmsFinanceIndicatorServiceImpl.class, FmsBalanceSheetServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class FmsFinanceAuditLogTest extends BaseDbUnitTest {

    private static final Long ACCOUNT_SET_ID = 1L;
    private static final Long USER_ID = 1024L;

    @Resource
    private FmsFinanceIndicatorServiceImpl financeIndicatorService;
    @Resource
    private FmsBalanceSheetServiceImpl balanceSheetService;
    @Resource
    private FmsBalanceSheetReportMapper balanceSheetReportMapper;
    @Resource
    private FmsBalanceSheetConfigMapper balanceSheetConfigMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private FmsAccountSetService accountSetService;
    @MockitoBean
    private FmsReportCommonService reportCommonService;
    @MockitoBean
    private FmsSubjectService subjectService;
    @MockitoBean
    private FmsInitialBalanceService initialBalanceService;
    @MockitoBean
    private FmsFinanceParameterService financeParameterService;
    @MockitoBean
    private FmsClosingPeriodService closingPeriodService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testFinanceIndicatorCreate_writesAuditRow() {
        login();

        // 准备参数：行次公式 L1 走行次分支，不依赖真实科目
        FmsFinanceIndicatorSaveReqVO reqVO = new FmsFinanceIndicatorSaveReqVO()
                .setAccountSetId(ACCOUNT_SET_ID).setName("现金").setCode("cash").setType(2)
                .setFormula("L1").setSort(1).setStatus(CommonStatusEnum.ENABLE.getStatus());
        when(reportCommonService.isLineFormula(anyString())).thenReturn(true);

        // 调用
        Long indicatorId = financeIndicatorService.createFinanceIndicator(reqVO, USER_ID);

        // 断言：system_operate_log 真落了一行，biz_id 为数字指标编号
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(indicatorId, row.getBizId());
        assertEquals(USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertEquals("FMS 首页财务指标", row.getType());
        assertEquals("创建财务指标", row.getSubType());
        assertTrue(row.getAction().contains("现金"), "action 应包含指标名称: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(indicatorId)),
                "action 应包含指标编号: " + row.getAction());
    }

    @Test
    public void testBalanceSheetFormulaUpdate_writesAuditRow() {
        login();

        // mock 数据：同一账套下报表快照与配置同名同位置，才能命中配置
        FmsBalanceSheetReportDO report = new FmsBalanceSheetReportDO().setAccountSetId(ACCOUNT_SET_ID)
                .setName("货币资金").setRowNo(1).setLevel(1).setSort(1).setEditable(true).setFormula("[]");
        balanceSheetReportMapper.insert(report);
        balanceSheetConfigMapper.insert(new FmsBalanceSheetConfigDO().setAccountSetId(ACCOUNT_SET_ID)
                .setName("货币资金").setRowNo(1).setLevel(1).setSort(1).setEditable(true).setFormula("[]"));
        when(reportCommonService.buildReportFormulaList(any(), any(), any(), eq(USER_ID)))
                .thenReturn(Collections.emptyList());
        // 准备参数：1 条公式
        FmsReportFormulaUpdateReqVO reqVO = new FmsReportFormulaUpdateReqVO()
                .setAccountSetId(ACCOUNT_SET_ID).setId(report.getId());
        reqVO.getFormulas().add(new FmsReportFormulaUpdateReqVO.Formula()
                .setSubjectId(103L).setOperator("+").setRules(0));

        // 调用
        balanceSheetService.updateBalanceSheetFormula(reqVO, USER_ID);

        // 断言：biz_id 取账套编号，action 带公式条数
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(ACCOUNT_SET_ID, row.getBizId());
        assertEquals(USER_ID, row.getUserId());
        assertEquals("FMS 报表公式", row.getType());
        assertEquals("更新资产负债表公式", row.getSubType());
        assertTrue(row.getAction().contains("【1】条公式"), "action 应包含公式条数: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(report.getId())),
                "action 应包含报表项目编号: " + row.getAction());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
