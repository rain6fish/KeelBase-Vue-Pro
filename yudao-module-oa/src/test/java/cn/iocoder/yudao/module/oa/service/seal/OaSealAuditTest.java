package cn.iocoder.yudao.module.oa.service.seal;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.seal.vo.OaSealSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.seal.OaSealDO;
import cn.iocoder.yudao.module.oa.dal.mysql.seal.OaSealMapper;
import cn.iocoder.yudao.module.oa.dal.redis.no.OaNoRedisDAO;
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

import static cn.iocoder.yudao.framework.common.util.object.BeanUtils.toBean;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the three seal-registry endpoints: asserts real rows in system_operate_log.
 * 印章台账三个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaSealServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaSealAuditTest extends BaseDbUnitTest {

    @Resource
    private OaSealService sealService;

    @Resource
    private OaSealMapper sealMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaNoRedisDAO noRedisDAO;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private OaSealApplyService sealApplyService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateSeal_writesOneAuditRow() {
        OaSealSaveReqVO reqVO = toBean(randomSealDO(), OaSealSaveReqVO.class).setId(null);
        when(noRedisDAO.generate(OaNoRedisDAO.SEAL_NO_PREFIX)).thenReturn("S-20261224");
        mockLoginUser();

        Long id = sealService.createSeal(reqVO);

        OperateLogDO row = singleRow();
        assertEquals(id, row.getBizId());
        assertEquals("OA 印章", row.getType());
        assertEquals("登记印章", row.getSubType());
        assertTrue(row.getAction().contains("S-20261224"), "action 应写明印章编号: " + row.getAction());
    }

    @Test
    public void testUpdateSeal_writesOneAuditRow() {
        OaSealDO seal = insertSeal();
        OaSealSaveReqVO reqVO = toBean(seal, OaSealSaveReqVO.class);
        mockLoginUser();

        sealService.updateSeal(reqVO);

        OperateLogDO row = singleRow();
        assertEquals(seal.getId(), row.getBizId());
        assertEquals("OA 印章", row.getType());
        assertEquals("更新印章", row.getSubType());
    }

    @Test
    public void testDeleteSeal_writesOneAuditRow() {
        OaSealDO seal = insertSeal();
        when(sealApplyService.getSealApplyCountBySealId(seal.getId())).thenReturn(0L);
        mockLoginUser();

        sealService.deleteSeal(seal.getId());

        OperateLogDO row = singleRow();
        assertEquals(seal.getId(), row.getBizId());
        assertEquals("OA 印章", row.getType());
        assertEquals("删除印章", row.getSubType());
    }

    private OaSealDO insertSeal() {
        OaSealDO seal = randomSealDO();
        sealMapper.insert(seal);
        return seal;
    }

    private OperateLogDO singleRow() {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals(Long.valueOf(1024L), rows.get(0).getUserId());
        return rows.get(0);
    }

    private static OaSealDO randomSealDO() {
        return randomPojo(OaSealDO.class, o -> o.setId(null).setDeptId(20L).setName("合同章").setType(1)
                .setKeeperUserId(40L).setKeeperDeptId(20L).setStatus(0).setSort(0));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
