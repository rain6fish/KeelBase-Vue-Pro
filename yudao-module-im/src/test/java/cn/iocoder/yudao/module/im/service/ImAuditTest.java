package cn.iocoder.yudao.module.im.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.im.controller.admin.manager.channel.vo.channel.ImChannelSaveReqVO;
import cn.iocoder.yudao.module.im.controller.admin.manager.face.vo.pack.ImFacePackSaveReqVO;
import cn.iocoder.yudao.module.im.controller.admin.manager.sensitiveword.vo.ImSensitiveWordSaveReqVO;
import cn.iocoder.yudao.module.im.service.channel.ImChannelMaterialService;
import cn.iocoder.yudao.module.im.service.channel.ImChannelServiceImpl;
import cn.iocoder.yudao.module.im.service.face.ImFacePackItemService;
import cn.iocoder.yudao.module.im.service.face.ImFacePackServiceImpl;
import cn.iocoder.yudao.module.im.service.sensitiveword.ImSensitiveWordServiceImpl;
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
 * IM audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on the manager-side writes really persist.
 *
 * IM 管理端业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明频道、表情包与敏感词上的 {@code @LogRecord} 真的落库。
 */
@Import({ImChannelServiceImpl.class, ImFacePackServiceImpl.class, ImSensitiveWordServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ImAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private ImChannelServiceImpl channelService;

    @Resource
    private ImFacePackServiceImpl facePackService;

    @Resource
    private ImSensitiveWordServiceImpl sensitiveWordService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private ImChannelMaterialService channelMaterialService;
    @MockitoBean
    private ImFacePackItemService facePackItemService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateChannel_writesOneAuditRow() {
        login();

        ImChannelSaveReqVO reqVO = new ImChannelSaveReqVO();
        reqVO.setCode("CH-" + System.nanoTime());
        reqVO.setName("频道");
        Long channelId = channelService.createChannel(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 频道", row.getType());
        assertEquals("新增频道", row.getSubType());
        assertEquals(channelId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(channelId)));
    }

    @Test
    public void testCreateFacePack_writesOneAuditRow() {
        login();

        ImFacePackSaveReqVO reqVO = new ImFacePackSaveReqVO();
        reqVO.setName("表情包-" + System.nanoTime());
        reqVO.setStatus(0);
        Long facePackId = facePackService.createFacePack(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 表情包", row.getType());
        assertEquals("新增表情包", row.getSubType());
        assertEquals(facePackId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateSensitiveWord_writesOneAuditRow() {
        login();

        ImSensitiveWordSaveReqVO reqVO = new ImSensitiveWordSaveReqVO();
        reqVO.setWord("敏感词" + System.nanoTime());
        Long wordId = sensitiveWordService.createSensitiveWord(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 敏感词", row.getType());
        assertEquals("新增敏感词", row.getSubType());
        assertEquals(wordId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
