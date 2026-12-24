package cn.iocoder.yudao.module.oa.service.supply;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.supply.vo.item.OaSupplyItemSaveReqVO;
import cn.iocoder.yudao.module.oa.controller.admin.supply.vo.item.OaSupplyItemStockInReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.supply.OaSupplyItemMapper;
import cn.iocoder.yudao.module.oa.enums.supply.OaSupplyManageTypeEnum;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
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
 * OA supply item audit behaviour test: reads the actual rows in {@code system_operate_log} for item create
 * and stock-in, proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 用品台账创建与入库的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaSupplyItemServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaSupplyItemAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private OaSupplyItemService supplyItemService;

    @Resource
    private OaSupplyItemMapper supplyItemMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaSupplyApplyService supplyApplyService;
    @MockitoBean
    private DeptApi deptApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndStockIn_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 调用创建用品
        OaSupplyItemSaveReqVO createReqVO = new OaSupplyItemSaveReqVO().setDeptId(10L)
                .setName("A4 打印纸").setNo("SP-001").setCategory(1)
                .setManageType(OaSupplyManageTypeEnum.CONSUMABLE.getType()).setUnit("包")
                .setStockQuantity(5).setMinStockQuantity(1).setStatus(0).setSort(1);
        Long itemId = supplyItemService.createSupplyItem(createReqVO);
        // 调用入库
        supplyItemService.stockInSupplyItem(new OaSupplyItemStockInReqVO().setId(itemId).setQuantity(3));

        // 断言 system_operate_log 落了两行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        OperateLogDO createRow = rows.stream()
                .filter(row -> "创建用品".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals("OA 用品台账", createRow.getType());
        assertEquals(itemId, createRow.getBizId());
        assertEquals(LOGIN_USER_ID, createRow.getUserId());
        assertTrue(createRow.getAction().contains("A4 打印纸"));
        assertTrue(createRow.getAction().contains("SP-001"));

        OperateLogDO stockInRow = rows.stream()
                .filter(row -> "用品入库".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals(itemId, stockInRow.getBizId());
        assertTrue(stockInRow.getAction().contains("入库 3 件"));
    }

}
