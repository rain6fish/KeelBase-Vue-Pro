// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_ACCESS_DENIED;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.project.PmsProjectAnnouncementDO;
import cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectAnnouncementService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * pms 公告读：主体就是调用方，投影只带公告本身。
 *
 * <p>这里钉五件事：**service 拿到的那个 userId 是调用方**（不是模型给的）、条数上限收在 1–50、项目编号必填、
 * 「不是你的项目」与「不存在的项目」交回**同一个答案**、且这两种之外的失败照旧抛出。
 *
 * <p>The pms announcement read: the subject is the caller, and the projection carries the announcement itself. Five
 * things are pinned — the {@code userId} the service receives is the caller's, the row cap is 1–50, the project id is
 * required, "not your project" and "no such project" answer alike, and any other failure is still thrown.
 */
class PmsProjectAnnouncementToolsTest {

    private static final String CALLER = "42";
    private static final Principal ADMIN = new Principal(CALLER, Principal.ROLE_ADMIN);

    private PmsProjectAnnouncementService service;
    private PmsProjectAnnouncementTools.ProjectAnnouncementsTool announcements;

    @BeforeEach
    void setUp() {
        service = mock(PmsProjectAnnouncementService.class);
        announcements = new PmsProjectAnnouncementTools.ProjectAnnouncementsTool(service);
    }

    @Test
    @SuppressWarnings("unchecked")
    void announcementsAreProjectedAndAskedAboutTheCaller() {
        when(service.getProjectAnnouncementList(9L, 42L))
                .thenReturn(List.of(announcement(1L, 9L, "项目启动")));

        ToolResult result = announcements.execute(Map.of("projectId", 9), ADMIN);

        assertTrue(result.success());
        Map<String, Object> answer = (Map<String, Object>) result.data();
        assertEquals(1, answer.get("count"));
        assertEquals(false, answer.get("truncated"));
        List<Map<String, Object>> rows = (List<Map<String, Object>>) answer.get("announcements");
        assertEquals(List.of("id", "projectId", "content", "fileUrls", "createTime"),
                List.copyOf(rows.get(0).keySet()));
        assertEquals("项目启动", rows.get(0).get("content"));

        verify(service).getProjectAnnouncementList(9L, 42L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void theRowCapIsClampedAndSaysWhenItBites() {
        List<PmsProjectAnnouncementDO> many = new ArrayList<>();
        for (long id = 1; id <= 60; id += 1) {
            many.add(announcement(id, 9L, "公告-" + id));
        }
        when(service.getProjectAnnouncementList(any(), eq(42L))).thenReturn(many);

        Map<String, Object> atMost = (Map<String, Object>) announcements
                .execute(Map.of("projectId", 9, "limit", 999), ADMIN).data();
        Map<String, Object> atLeast = (Map<String, Object>) announcements
                .execute(Map.of("projectId", 9, "limit", 0), ADMIN).data();

        assertEquals(PmsProjectAnnouncementTools.MAX_LIMIT, atMost.get("count"));
        assertEquals(true, atMost.get("truncated"));
        assertEquals(1, atLeast.get("count"));
        assertEquals(true, atLeast.get("truncated"));
    }

    @Test
    void theProjectIsRequired() {
        ToolResult result = announcements.execute(Map.of(), ADMIN);

        assertFalse(result.success());
        verify(service, never()).getProjectAnnouncementList(any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void anotherProjectAndAMissingOneAnswerAlike() {
        when(service.getProjectAnnouncementList(9L, 42L))
                .thenThrow(exception(PROJECT_ACCESS_DENIED));
        when(service.getProjectAnnouncementList(10L, 42L))
                .thenThrow(exception(PROJECT_NOT_EXISTS));

        Map<String, Object> theirs = (Map<String, Object>) announcements
                .execute(Map.of("projectId", 9), ADMIN).data();
        Map<String, Object> missing = (Map<String, Object>) announcements
                .execute(Map.of("projectId", 10), ADMIN).data();

        assertEquals(0, theirs.get("count"));
        assertEquals(List.of(), theirs.get("announcements"));
        assertEquals(theirs, missing);
    }

    @Test
    void otherFailuresAreNotSwallowed() {
        ErrorCode unrelated = new ErrorCode(1_053_100_099, "数据库故障");
        when(service.getProjectAnnouncementList(9L, 42L)).thenThrow(exception(unrelated));

        assertThrows(RuntimeException.class,
                () -> announcements.execute(Map.of("projectId", 9), ADMIN));
    }

    @Test
    void theRouteReadsTheProjectOutOfTheMessage() {
        Map<String, Object> args = new PmsProjectAnnouncementTools.ProjectAnnouncementsRoute()
                .args(Map.of("message", "看看项目 9 的项目公告"));

        assertEquals("9", args.get("projectId"));
    }

    @Test
    void theFaceDeclaresItsContract() {
        assertEquals("list_project_announcements", announcements.name());
        assertEquals("R1", announcements.riskLevel());
    }

    private static PmsProjectAnnouncementDO announcement(Long id, Long projectId, String content) {
        PmsProjectAnnouncementDO row = new PmsProjectAnnouncementDO();
        row.setId(id);
        row.setProjectId(projectId);
        row.setContent(content);
        row.setFileUrls(List.of("https://example.com/" + id + ".pdf"));
        row.setCreator("7");
        row.setCreateTime(LocalDateTime.of(2026, 11, 8, 9, 0));
        return row;
    }
}
