package cn.iocoder.yudao.module.fms.service.config;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.subject.FmsSubjectImportExcelVO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAccountSetDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;
import cn.iocoder.yudao.module.fms.service.closing.FmsClosingSchemeService;
import cn.iocoder.yudao.module.fms.service.closing.FmsClosingTemplateService;
import cn.iocoder.yudao.module.fms.service.voucher.FmsVoucherService;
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

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * FMS 科目导入端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明导入的 {@code @LogRecord} 真的落库，且 action 带导入条数与成功编码。
 * // FMS subject-import audit behaviour test: reads actual rows in system_operate_log.
 */
@Import({FmsSubjectServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class FmsSubjectImportAuditLogTest extends BaseDbUnitTest {

    private static final Long ACCOUNT_SET_ID = 1L;
    private static final Long USER_ID = 1024L;

    @Resource
    private FmsSubjectServiceImpl subjectService;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private FmsAccountSetService accountSetService;
    @MockitoBean
    private FmsFinanceParameterService financeParameterService;
    @MockitoBean
    private FmsAuxiliaryTypeService auxiliaryTypeService;
    @MockitoBean
    private FmsAuxiliaryItemService auxiliaryItemService;
    @MockitoBean
    private FmsCurrencyService currencyService;
    @MockitoBean
    private FmsVoucherService voucherService;
    @MockitoBean
    private FmsVoucherTemplateService voucherTemplateService;
    @MockitoBean
    private FmsInitialBalanceService initialBalanceService;
    @MockitoBean
    private FmsAuxiliaryCombinationService auxiliaryCombinationService;
    @MockitoBean
    private FmsClosingSchemeService closingSchemeService;
    @MockitoBean
    private FmsClosingTemplateService closingTemplateService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSubjectImport_writesAuditRow() {
        login();

        // mock 数据：账套可写且有默认编码规则
        FmsAccountSetDO accountSet = new FmsAccountSetDO().setId(ACCOUNT_SET_ID);
        when(accountSetService.validateAccountSetWritePermission(ACCOUNT_SET_ID, USER_ID)).thenReturn(accountSet);
        when(financeParameterService.getFinanceParameter(ACCOUNT_SET_ID)).thenReturn(new FmsFinanceParameterDO()
                .setLevel(FmsFinanceParameterDO.DEFAULT_LEVEL)
                .setSubjectCodeRule(FmsFinanceParameterDO.DEFAULT_SUBJECT_CODE_RULE));
        // 准备参数：父科目 + 子科目
        List<FmsSubjectImportExcelVO> importSubjects = Arrays.asList(
                FmsSubjectImportExcelVO.builder().code("100101").name("人民币现金")
                        .parentSubjectCode("1001").balanceDirection("借").categoryName("流动资产").build(),
                FmsSubjectImportExcelVO.builder().code("1001").name("库存现金")
                        .parentSubjectCode("0").balanceDirection("借").categoryName("流动资产").build());

        // 调用
        subjectService.importSubjectList(ACCOUNT_SET_ID, importSubjects, USER_ID);

        // 断言：biz_id 取账套编号，action 带导入条数与成功编码
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(ACCOUNT_SET_ID, row.getBizId());
        assertEquals(USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertEquals("FMS 科目", row.getType());
        assertEquals("导入科目", row.getSubType());
        assertTrue(row.getAction().contains("2"), "action 应包含导入条数: " + row.getAction());
        assertTrue(row.getAction().contains("1001"), "action 应包含成功编码: " + row.getAction());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
