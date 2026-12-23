package cn.iocoder.yudao.module.member.service.config;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.controller.admin.config.vo.MemberConfigSaveReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.config.MemberConfigDO;
import cn.iocoder.yudao.module.member.dal.mysql.config.MemberConfigMapper;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for saving the member config: asserts real rows in system_operate_log.
 * 保存会员配置的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({MemberConfigServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // the test slice has no Boot AopAutoConfiguration / 测试切片没有 Boot 的 AopAutoConfiguration
public class MemberConfigServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private MemberConfigServiceImpl configService;

    @Resource
    private MemberConfigMapper memberConfigMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSaveConfig_writesAuditRow() {
        mockLoginUser();

        configService.saveConfig(buildSaveReqVO(100));
        // 第二次保存走更新分支，bizNo 仍是那条配置的编号
        configService.saveConfig(buildSaveReqVO(200));

        List<MemberConfigDO> configs = memberConfigMapper.selectList();
        assertEquals(1, configs.size());
        Long configId = configs.get(0).getId();

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        for (OperateLogDO row : rows) {
            assertEquals(configId, row.getBizId());
            assertEquals("MEMBER 会员配置", row.getType());
            assertEquals("保存会员配置", row.getSubType());
            assertEquals(Long.valueOf(1024L), row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
            assertTrue(row.getAction().contains(String.valueOf(configId)),
                    "action 应写明配置编号: " + row.getAction());
        }
    }

    private static MemberConfigSaveReqVO buildSaveReqVO(int givePoint) {
        MemberConfigSaveReqVO reqVO = new MemberConfigSaveReqVO();
        reqVO.setPointTradeDeductEnable(true);
        reqVO.setPointTradeDeductUnitPrice(10);
        reqVO.setPointTradeDeductMaxPrice(100);
        reqVO.setPointTradeGivePoint(givePoint);
        return reqVO;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
