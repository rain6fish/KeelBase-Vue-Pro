package cn.iocoder.yudao.module.system.service.notice;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.api.websocket.WebSocketSenderApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.notice.vo.NoticeSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.notice.NoticeDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notice.NoticeMapper;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static cn.iocoder.yudao.module.system.enums.LogRecordConstants.SYSTEM_NOTICE_UPDATE_SUCCESS;

/**
 * Audit behaviour test for the notice update endpoint: the audit row must not carry the
 * notice body, and a 3000-character body must still leave one row behind.
 * 公告更新接口的审计行为测试：审计行不得携带公告正文，且 3000 字正文仍必须落一行。
 */
@Import({NoticeServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class NoticeServiceImplAuditTest extends BaseDbUnitTest {

    private static final String BODY_SENTINEL = "BODY-SENTINEL-";

    @Resource
    private NoticeServiceImpl noticeService;
    @Resource
    private NoticeMapper noticeMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private WebSocketSenderApi webSocketSenderApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateNotice_longBody_keepsRowAndOmitsBody() {
        NoticeDO notice = new NoticeDO();
        notice.setTitle("公告标题");
        notice.setType(1);
        notice.setContent("初始正文");
        notice.setStatus(0);
        noticeMapper.insert(notice);
        mockLoginUser();

        String longBody = BODY_SENTINEL + "x".repeat(3000);
        NoticeSaveReqVO reqVO = new NoticeSaveReqVO();
        reqVO.setId(notice.getId());
        reqVO.setTitle("公告标题");
        reqVO.setType(1);
        reqVO.setContent(longBody);
        reqVO.setStatus(0);
        noticeService.updateNotice(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size(), "正文超长也必须落一行审计");
        OperateLogDO row = rows.get(0);
        assertEquals(notice.getId(), row.getBizId());
        assertEquals("更新公告", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("公告标题"));
        assertFalse(row.getAction().contains(BODY_SENTINEL), "action 不得携带公告正文: " + row.getAction());
        assertTrue(row.getAction().length() <= 2000, "action 不得超过 2000 字符");
    }

    @Test
    public void testNoticeUpdateTemplate_hasNoDiffPlaceholder() {
        // 测试切片未装配 bizlog 的 _DIFF 函数，行为断言无法暴露它；直接钉住模板本身。
        assertFalse(SYSTEM_NOTICE_UPDATE_SUCCESS.contains("_DIFF"),
                "公告更新模板不得使用 _DIFF，否则正文会进入 action: " + SYSTEM_NOTICE_UPDATE_SUCCESS);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
