package cn.iocoder.yudao.module.oa.service.supply;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.oa.controller.admin.supply.vo.issue.OaSupplyIssueReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.supply.OaSupplyApplyDO;
import cn.iocoder.yudao.module.oa.dal.dataobject.supply.OaSupplyApplyItemDO;
import cn.iocoder.yudao.module.oa.dal.dataobject.supply.OaSupplyItemDO;
import cn.iocoder.yudao.module.oa.dal.mysql.supply.OaSupplyApplyItemMapper;
import cn.iocoder.yudao.module.oa.dal.mysql.supply.OaSupplyItemMapper;
import cn.iocoder.yudao.module.oa.enums.supply.OaSupplyApplyItemStatusEnum;
import cn.iocoder.yudao.module.oa.enums.supply.OaSupplyManageTypeEnum;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * OA supply issue audit behaviour test: reads the actual row in {@code system_operate_log} for issuing
 * items, proving {@code @LogRecord} persists and the stock deduction still happens.
 *
 * OA 用品发放的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，且库存扣减照旧。
 */
@Import({OaSupplyIssueServiceImpl.class, OaSupplyItemServiceImpl.class, OperateLogServiceImpl.class,
        OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaSupplyIssueAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private OaSupplyIssueService supplyIssueService;

    @Resource
    private OaSupplyItemMapper supplyItemMapper;

    @Resource
    private OaSupplyApplyItemMapper supplyApplyItemMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaSupplyApplyService supplyApplyService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testIssueSupply_writesOneAuditRowAndDeductsStock() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备用品与已审批通过的领用申请
        OaSupplyItemDO item = new OaSupplyItemDO().setDeptId(10L).setName("A4 打印纸").setNo("SP-001")
                .setCategory(1).setUnit("包")
                .setManageType(OaSupplyManageTypeEnum.CONSUMABLE.getType()).setStockQuantity(10)
                .setStatus(0);
        supplyItemMapper.insert(item);
        Long applyId = 500L;
        when(supplyApplyService.getSupplyApply(applyId)).thenReturn(new OaSupplyApplyDO().setId(applyId)
                .setStatus(BpmProcessInstanceStatusEnum.APPROVE.getStatus()));
        OaSupplyApplyItemDO applyItem = new OaSupplyApplyItemDO().setApplyId(applyId).setItemId(item.getId())
                .setItemName(item.getName()).setManageType(OaSupplyManageTypeEnum.CONSUMABLE.getType())
                .setApplyQuantity(3).setIssuedQuantity(0).setReturnedQuantity(0)
                .setStatus(OaSupplyApplyItemStatusEnum.PENDING.getStatus());
        supplyApplyItemMapper.insert(applyItem);

        // 调用发放
        supplyIssueService.issueSupply(new OaSupplyIssueReqVO().setId(applyItem.getId())
                .setIssuedQuantity(3).setIssueRemark("已当面签收"), LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向领用明细
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("OA 用品发放", row.getType());
        assertEquals("发放用品", row.getSubType());
        assertEquals(applyItem.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("3 件"));
        // 库存照旧扣减：10 - 3 = 7
        assertEquals(7, supplyItemMapper.selectById(item.getId()).getStockQuantity());
    }

}
