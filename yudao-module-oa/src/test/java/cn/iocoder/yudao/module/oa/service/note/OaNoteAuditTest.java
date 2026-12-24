package cn.iocoder.yudao.module.oa.service.note;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.note.vo.OaNoteSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.note.OaNoteCategoryDO;
import cn.iocoder.yudao.module.oa.dal.mysql.note.OaNoteMapper;
import cn.iocoder.yudao.module.oa.dal.mysql.note.OaNoteReceiverMapper;
import cn.iocoder.yudao.module.oa.enums.note.OaNoteTypeEnum;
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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * OA note audit behaviour test: reads the actual rows in {@code system_operate_log} for note create and
 * share update, proving {@code @LogRecord} persists and bodies never reach the action.
 *
 * OA 笔记创建与共享更新的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，且正文不进入 action。
 */
@Import({OaNoteServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaNoteAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long CATEGORY_ID = 10L;

    @Resource
    private OaNoteService noteService;

    @Resource
    private OaNoteMapper noteMapper;

    @Resource
    private OaNoteReceiverMapper noteReceiverMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaNoteCategoryService noteCategoryService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateNoteAndUpdateShare_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        when(noteCategoryService.validateNoteCategoryOwner(CATEGORY_ID, LOGIN_USER_ID))
                .thenReturn(new OaNoteCategoryDO().setId(CATEGORY_ID));

        // 调用创建笔记
        OaNoteSaveReqVO reqVO = new OaNoteSaveReqVO().setCategoryId(CATEGORY_ID)
                .setType(OaNoteTypeEnum.PRIVATE.getType()).setPriority(2)
                .setTitle("会议纪要").setContent("SECRET-NOTE-BODY")
                .setFileUrls(Collections.emptyList());
        Long noteId = noteService.createNote(reqVO, LOGIN_USER_ID);
        // 调用更新共享：两名接收人
        noteService.updateNoteShare(noteId, List.of(7L, 8L), LOGIN_USER_ID);

        // 断言 system_operate_log 落了两行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        OperateLogDO createRow = rows.stream()
                .filter(row -> "创建笔记".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals("OA 笔记", createRow.getType());
        assertEquals(noteId, createRow.getBizId());
        assertEquals(LOGIN_USER_ID, createRow.getUserId());
        assertTrue(createRow.getAction().contains("会议纪要"));
        // 正文一律不进 action
        assertFalse(createRow.getAction().contains("SECRET-NOTE-BODY"));

        OperateLogDO shareRow = rows.stream()
                .filter(row -> "更新笔记分享".equals(row.getSubType())).findFirst().orElseThrow();
        assertEquals(noteId, shareRow.getBizId());
        assertTrue(shareRow.getAction().contains("接收人 2 人"));
    }

}
