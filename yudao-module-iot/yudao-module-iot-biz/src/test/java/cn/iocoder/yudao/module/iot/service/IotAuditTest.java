package cn.iocoder.yudao.module.iot.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.iot.controller.admin.ota.vo.firmware.IotOtaFirmwareCreateReqVO;
import cn.iocoder.yudao.module.iot.controller.admin.product.vo.product.IotProductSaveReqVO;
import cn.iocoder.yudao.module.iot.dal.dataobject.ota.IotOtaTaskDO;
import cn.iocoder.yudao.module.iot.dal.mysql.ota.IotOtaTaskMapper;
import cn.iocoder.yudao.module.iot.enums.ota.IotOtaTaskStatusEnum;
import cn.iocoder.yudao.module.iot.service.device.IotDeviceService;
import cn.iocoder.yudao.module.iot.service.device.property.IotDevicePropertyService;
import cn.iocoder.yudao.module.iot.service.ota.IotOtaFirmwareServiceImpl;
import cn.iocoder.yudao.module.iot.service.ota.IotOtaTaskRecordService;
import cn.iocoder.yudao.module.iot.service.ota.IotOtaTaskServiceImpl;
import cn.iocoder.yudao.module.iot.service.product.IotProductServiceImpl;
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
 * IoT audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on the admin writes really persist.
 *
 * IoT 业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明产品、固件与 OTA 任务上的 {@code @LogRecord} 真的落库。
 */
@Import({IotProductServiceImpl.class, IotOtaFirmwareServiceImpl.class, IotOtaTaskServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class IotAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private IotProductServiceImpl productService;

    @Resource
    private IotOtaFirmwareServiceImpl otaFirmwareService;

    @Resource
    private IotOtaTaskServiceImpl otaTaskService;

    @Resource
    private IotOtaTaskMapper otaTaskMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private IotDeviceService deviceService;
    @MockitoBean
    private IotDevicePropertyService devicePropertyService;
    @MockitoBean
    private IotOtaTaskRecordService otaTaskRecordService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateProduct_writesOneAuditRow() {
        login();

        IotProductSaveReqVO reqVO = new IotProductSaveReqVO();
        reqVO.setName("产品");
        reqVO.setProductKey("pk-" + System.nanoTime());
        Long productId = productService.createProduct(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IoT 产品", row.getType());
        assertEquals("创建产品", row.getSubType());
        assertEquals(productId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(productId)));
    }

    @Test
    public void testUpdateProductStatus_writesOneAuditRow() {
        login();

        IotProductSaveReqVO productReqVO = new IotProductSaveReqVO();
        productReqVO.setName("状态产品");
        productReqVO.setProductKey("pk-st-" + System.nanoTime());
        Long productId = productService.createProduct(productReqVO);
        operateLogMapper.delete(null);

        productService.updateProductStatus(productId, 0);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IoT 产品", row.getType());
        assertEquals("更新产品状态", row.getSubType());
        assertEquals(productId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCancelOtaTask_writesOneAuditRow() {
        login();

        IotOtaTaskDO task = randomPojo(IotOtaTaskDO.class, o -> o
                .setStatus(IotOtaTaskStatusEnum.IN_PROGRESS.getStatus()));
        otaTaskMapper.insert(task);
        Long taskId = task.getId();

        otaTaskService.cancelOtaTask(taskId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IoT OTA 升级任务", row.getType());
        assertEquals("取消升级任务", row.getSubType());
        assertEquals(taskId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
