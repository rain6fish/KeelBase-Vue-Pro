package cn.iocoder.yudao.module.member.service.level;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.controller.admin.user.vo.MemberUserUpdateLevelReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.level.MemberLevelDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.level.MemberLevelMapper;
import cn.iocoder.yudao.module.member.service.user.MemberUserService;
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
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the admin member-level adjustment: asserts real rows in system_operate_log.
 * 管理员调整会员等级的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({MemberLevelServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // the test slice has no Boot AopAutoConfiguration / 测试切片没有 Boot 的 AopAutoConfiguration
public class MemberLevelServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private MemberLevelServiceImpl levelService;

    @Resource
    private MemberLevelMapper memberLevelMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MemberLevelRecordService memberLevelRecordService;
    @MockitoBean
    private MemberExperienceRecordService memberExperienceRecordService;
    @MockitoBean
    private MemberUserService memberUserService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateUserLevel_writesAuditRow() {
        MemberLevelDO targetLevel = insertLevel("黄金会员", 2, 100);
        // The old level is a fixed non-existent id: the assertion only reads the old/new ids recorded in the action.
        // 旧等级取一个不存在的编号：断言只看 action 记下的新旧编号，不依赖自增 id 起点
        when(memberUserService.getUser(1L)).thenReturn(new MemberUserDO().setId(1L)
                .setLevelId(99L).setExperience(0));
        mockLoginUser();

        MemberUserUpdateLevelReqVO reqVO = new MemberUserUpdateLevelReqVO()
                .setId(1L).setLevelId(targetLevel.getId()).setReason("测试调整");
        levelService.updateUserLevel(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(1L), row.getBizId());
        assertEquals("MEMBER 会员用户", row.getType());
        assertEquals("管理员调整会员等级", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("从 99 调整为 " + targetLevel.getId()),
                "action 应写明新旧等级编号: " + row.getAction());
    }

    private MemberLevelDO insertLevel(String name, int level, int experience) {
        MemberLevelDO levelDO = new MemberLevelDO().setName(name).setLevel(level).setExperience(experience)
                .setDiscountPercent(100).setIcon("").setBackgroundUrl("").setStatus(0);
        memberLevelMapper.insert(levelDO);
        return levelDO;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
