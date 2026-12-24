package cn.iocoder.yudao.module.pay.service.channel;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.controller.admin.channel.vo.PayChannelCreateReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.channel.vo.PayChannelUpdateReqVO;
import cn.iocoder.yudao.module.pay.framework.pay.core.client.PayClientFactory;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * 支付渠道三条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，且 action 不含渠道配置原文。
 *
 * Audit behaviour test for the three pay-channel writes: asserts real rows in system_operate_log and
 * that the action never carries the raw channel config.
 */
@Import({PayChannelServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayChannelServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayChannelServiceImpl channelService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayClientFactory payClientFactory;
    @MockitoBean
    private Validator validator;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testChannelLifecycle_writesThreeRowsWithoutConfig() {
        mockLoginUser();
        lenient().when(validator.validate(any())).thenReturn(java.util.Set.of());

        PayChannelCreateReqVO createReqVO = new PayChannelCreateReqVO();
        createReqVO.setAppId(1L);
        createReqVO.setCode("none");
        createReqVO.setConfig("{}");
        createReqVO.setStatus(0);
        createReqVO.setFeeRate(0.006);
        Long id = channelService.createChannel(createReqVO);

        PayChannelUpdateReqVO updateReqVO = new PayChannelUpdateReqVO();
        updateReqVO.setId(id);
        updateReqVO.setConfig("{}");
        channelService.updateChannel(updateReqVO);
        channelService.deleteChannel(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建支付渠道", "更新支付渠道", "删除支付渠道"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().allMatch(row -> row.getAction().contains("none")),
                "action 应含渠道编码: " + rows);
        assertTrue(rows.stream().noneMatch(row -> row.getAction().contains("{")),
                "action 不得写渠道配置原文: " + rows);
        assertNull(channelService.getChannel(id));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
