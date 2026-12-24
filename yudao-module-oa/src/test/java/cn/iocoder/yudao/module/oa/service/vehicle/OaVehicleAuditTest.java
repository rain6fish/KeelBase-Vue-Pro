package cn.iocoder.yudao.module.oa.service.vehicle;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.vehicle.vo.OaVehicleSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.vehicle.OaVehicleMapper;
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

/**
 * Audit behaviour test for the vehicle create/update/delete endpoints: asserts real rows in system_operate_log.
 * 车辆建改删三个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaVehicleServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaVehicleAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private OaVehicleService vehicleService;

    @Resource
    private OaVehicleMapper vehicleMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private OaVehicleApplyService vehicleApplyService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateUpdateDeleteVehicle_writeThreeAuditRows() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        OaVehicleSaveReqVO createReqVO = new OaVehicleSaveReqVO().setNo("京A12345").setName("商务车").setType("1")
                .setSeatCount(5);
        Long vehicleId = vehicleService.createVehicle(createReqVO);
        vehicleService.updateVehicle(new OaVehicleSaveReqVO().setId(vehicleId)
                .setNo("京A12345").setName("商务车 V2").setType("1").setSeatCount(5));
        vehicleService.deleteVehicle(vehicleId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        rows.forEach(row -> {
            assertEquals("OA 车辆", row.getType());
            assertEquals(vehicleId, row.getBizId());
            assertEquals(LOGIN_USER_ID, row.getUserId());
        });
    }

}
