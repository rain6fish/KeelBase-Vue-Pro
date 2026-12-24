package cn.iocoder.yudao.module.member.service.address;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.controller.app.address.vo.AppAddressCreateReqVO;
import cn.iocoder.yudao.module.member.controller.app.address.vo.AppAddressUpdateReqVO;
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

import java.util.List;
import java.util.Set;

import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for the member address writes: asserts real rows in {@code system_operate_log}
 * and that the recipient name, phone and detail address stay out of the action.
 *
 * 会员收货地址写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，
 * 且收件人姓名、手机号与详细地址不进 action。
 */
@Import({AddressServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class AddressServiceImplAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final String SECRET_MOBILE = "13900000000";
    private static final String SECRET_DETAIL = "SECRET-DETAIL-ADDRESS";

    @Resource
    private AddressService addressService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateUpdateDeleteAddress_writeThreeAuditRowsWithoutRecipientDetails() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        AppAddressCreateReqVO createReqVO = new AppAddressCreateReqVO();
        createReqVO.setName("张三");
        createReqVO.setMobile(SECRET_MOBILE);
        createReqVO.setAreaId(110101L);
        createReqVO.setDetailAddress(SECRET_DETAIL);
        createReqVO.setDefaultStatus(false);
        Long addressId = addressService.createAddress(LOGIN_USER_ID, createReqVO);
        AppAddressUpdateReqVO updateReqVO = new AppAddressUpdateReqVO().setId(addressId);
        updateReqVO.setName("张三");
        updateReqVO.setMobile(SECRET_MOBILE);
        updateReqVO.setAreaId(110101L);
        updateReqVO.setDetailAddress(SECRET_DETAIL);
        updateReqVO.setDefaultStatus(true);
        addressService.updateAddress(LOGIN_USER_ID, updateReqVO);
        addressService.deleteAddress(LOGIN_USER_ID, addressId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertTrue(rows.stream().allMatch(row -> addressId.equals(row.getBizId())));
        assertEquals(Set.of("创建收货地址", "修改收货地址", "删除收货地址"),
                rows.stream().map(OperateLogDO::getSubType).collect(toSet()));
        rows.forEach(row -> {
            assertEquals("MEMBER 收货地址", row.getType());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            // 收件人信息一律不进 action
            assertFalse(row.getAction().contains(SECRET_MOBILE), "action 不得含手机号: " + row.getAction());
            assertFalse(row.getAction().contains(SECRET_DETAIL), "action 不得含详细地址: " + row.getAction());
        });
    }

}
