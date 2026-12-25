package cn.iocoder.yudao.module.mes.service.wm;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.wm.miscissue.vo.MesWmMiscIssueSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.miscreceipt.vo.MesWmMiscReceiptSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.miscissue.MesWmMiscIssueDO;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.miscissue.MesWmMiscIssueMapper;
import cn.iocoder.yudao.module.mes.enums.wm.MesWmMiscIssueStatusEnum;
import cn.iocoder.yudao.module.mes.service.wm.miscissue.MesWmMiscIssueLineService;
import cn.iocoder.yudao.module.mes.service.wm.miscissue.MesWmMiscIssueServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.miscreceipt.MesWmMiscReceiptLineService;
import cn.iocoder.yudao.module.mes.service.wm.miscreceipt.MesWmMiscReceiptServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.transaction.MesWmTransactionService;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wm misc issue / receipt audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on misc issue and misc receipt really persist.
 *
 * 仓储杂项出库/入库业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明杂项出库与杂项入库上的 {@code @LogRecord} 真的落库。
 */
@Import({MesWmMiscIssueServiceImpl.class, MesWmMiscReceiptServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesWmMiscAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesWmMiscIssueServiceImpl miscIssueService;

    @Resource
    private MesWmMiscReceiptServiceImpl miscReceiptService;

    @Resource
    private MesWmMiscIssueMapper miscIssueMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesWmMiscIssueLineService miscIssueLineService;
    @MockitoBean
    private MesWmMiscReceiptLineService miscReceiptLineService;
    @MockitoBean
    private MesWmTransactionService wmTransactionService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateMiscIssue_writesOneAuditRow() {
        login();

        MesWmMiscIssueSaveReqVO reqVO = new MesWmMiscIssueSaveReqVO();
        reqVO.setCode("MI-" + System.nanoTime());
        Long issueId = miscIssueService.createMiscIssue(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 杂项出库", row.getType());
        assertEquals("创建杂项出库", row.getSubType());
        assertEquals(issueId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(issueId)));
    }

    @Test
    public void testCancelMiscIssue_writesOneAuditRow() {
        login();

        MesWmMiscIssueDO issue = randomPojo(MesWmMiscIssueDO.class, o ->
                o.setStatus(MesWmMiscIssueStatusEnum.PREPARE.getStatus()));
        miscIssueMapper.insert(issue);
        Long issueId = issue.getId();

        miscIssueService.cancelMiscIssue(issueId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 杂项出库", row.getType());
        assertEquals("取消杂项出库", row.getSubType());
        assertEquals(issueId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateMiscReceipt_writesOneAuditRow() {
        login();

        MesWmMiscReceiptSaveReqVO reqVO = new MesWmMiscReceiptSaveReqVO();
        reqVO.setCode("MR-" + System.nanoTime());
        Long receiptId = miscReceiptService.createMiscReceipt(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 杂项入库", row.getType());
        assertEquals("创建杂项入库", row.getSubType());
        assertEquals(receiptId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(receiptId)));
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
