// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_ACCESS_DENIED;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.PROJECT_NOT_EXISTS;
import static cn.iocoder.yudao.module.pms.enums.ErrorCodeConstants.WORK_ITEM_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.workitem.PmsWorkItemCommentDO;
import cn.iocoder.yudao.module.pms.service.pm.workitem.PmsWorkItemCommentService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 评论工具面的五件事：**按工作项编号问一次评论清单**、**读不到的工作项与不存在的工作项同一个答案**、
 * **其它业务错误不被吞掉**、**投影是整份允许清单、不带身份**，以及**没有本地调用方时不碰任何数据**；
 * 另验明细上限与路由的抽取、触发词不撞既有短语。
 *
 * <p>Five things the comment face does: ask for one comment list by work item id, answer "no such work item" the same
 * way for a row the caller may not read and one that is missing, let other business errors through, project the whole
 * allow-list without identity, and touch no data when no local caller can be named; plus the record cap, the route's
 * identifier extraction and its triggers steering clear of the existing phrases.
 */
class PmsWorkItemCommentToolsTest {

    private static final String CALLER = "42";
    private static final long CALLER_ID = 42L;

    private PmsWorkItemCommentService service;
    private PmsWorkItemCommentTools.WorkItemCommentsTool tool;

    @BeforeEach
    void setUp() {
        service = mock(PmsWorkItemCommentService.class);
        tool = new PmsWorkItemCommentTools.WorkItemCommentsTool(service);
    }

    @Test
    void theReadAsksByTheWorkItemIdAndNamesTheCaller() {
        when(service.getWorkItemCommentList(600L, CALLER_ID)).thenReturn(comments(3));

        assertTrue(tool.execute(Map.of("workItemId", "600"), caller()).success());
        verify(service).getWorkItemCommentList(600L, CALLER_ID);
    }

    @Test
    void anothersWorkItemAndAMissingOneAreTheSameAnswer() {
        when(service.getWorkItemCommentList(600L, CALLER_ID))
                .thenThrow(new ServiceException(PROJECT_ACCESS_DENIED));
        when(service.getWorkItemCommentList(404L, CALLER_ID))
                .thenThrow(new ServiceException(WORK_ITEM_NOT_EXISTS));

        ToolResult theirs = tool.execute(Map.of("workItemId", "600"), caller());
        ToolResult missing = tool.execute(Map.of("workItemId", "404"), caller());

        assertTrue(theirs.success());
        assertEquals(Map.of("hasWorkItem", false), theirs.data(),
                "a work item the caller may not read and one that does not exist must be the same answer");
        assertEquals(theirs.data(), missing.data());
    }

    @Test
    void aVanishedProjectIsTheSameAnswerToo() {
        when(service.getWorkItemCommentList(600L, CALLER_ID))
                .thenThrow(new ServiceException(PROJECT_NOT_EXISTS));

        ToolResult vanished = tool.execute(Map.of("workItemId", "600"), caller());

        assertTrue(vanished.success());
        assertEquals(Map.of("hasWorkItem", false), vanished.data(),
                "the project behind the work item being gone says the same thing as the work item being gone");
    }

    @Test
    void otherBusinessErrorsAreNotSwallowed() {
        when(service.getWorkItemCommentList(600L, CALLER_ID))
                .thenThrow(new ServiceException(1_053_120_099, "评论不合法"));

        // TenantUtils 把业务异常包成 RuntimeException；这里要看的是**它没被当成「读不到」吞掉**。
        // TenantUtils wraps a business exception in a RuntimeException; what matters is that it was **not**
        // swallowed as "no such work item".
        RuntimeException raised = assertThrows(RuntimeException.class,
                () -> tool.execute(Map.of("workItemId", "600"), caller()));

        assertTrue(raised.getCause() instanceof ServiceException, "the business error must surface as itself");
        assertEquals(1_053_120_099, ((ServiceException) raised.getCause()).getCode(),
                "only the access-or-absence codes are normalised");
    }

    @Test
    void noIdentifierIsARequestFailureAndTouchesNoData() {
        ToolResult result = tool.execute(Map.of(), caller());

        assertFalse(result.success());
        assertEquals("give a work item id (workItemId)", result.error());
        verifyNoInteractions(service);
    }

    @Test
    void aNonNumericIdentifierIsARequestFailureAndTouchesNoData() {
        ToolResult result = tool.execute(Map.of("workItemId", "not-a-number"), caller());

        assertFalse(result.success());
        assertEquals("give a work item id (workItemId)", result.error());
        verifyNoInteractions(service);
    }

    @Test
    void aCallerWithoutALocalUserIdTouchesNoData() {
        ToolResult result = tool.execute(Map.of("workItemId", "600"),
                new Principal(null, Principal.ROLE_USER));

        assertFalse(result.success());
        assertEquals("there is no local caller to ask about", result.error());
        verifyNoInteractions(service);
    }

    @Test
    void theProjectionCarriesTheDiscussionButNoIdentity() {
        when(service.getWorkItemCommentList(600L, CALLER_ID)).thenReturn(comments(2));

        ToolResult result = tool.execute(Map.of("workItemId", "600"), caller());

        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) result.data();
        assertEquals(List.of("hasWorkItem", "workItemId", "commentCount", "truncated", "comments"),
                List.copyOf(out.keySet()),
                "the projection is the whole allow-list — identity must not reappear");
        assertEquals(Boolean.TRUE, out.get("hasWorkItem"));
        assertEquals(600L, out.get("workItemId"));
        assertEquals(2, out.get("commentCount"));
        assertEquals(Boolean.FALSE, out.get("truncated"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> comments = (List<Map<String, Object>>) out.get("comments");
        assertEquals(List.of("id", "mainId", "content", "createTime"), List.copyOf(comments.get(0).keySet()));
        assertFalse(comments.get(0).containsKey("userId"));
        assertFalse(comments.get(0).containsKey("replyUserId"));
        assertFalse(comments.get(0).containsKey("userName"));
        assertFalse(comments.get(0).containsKey("replyUserName"));
    }

    @Test
    void theLimitCapsTheRowsButNotTheCount() {
        when(service.getWorkItemCommentList(600L, CALLER_ID)).thenReturn(comments(5));

        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) tool
                .execute(Map.of("workItemId", "600", "limit", "2"), caller()).data();

        assertEquals(5, out.get("commentCount"), "the count is every row the module returned");
        assertEquals(Boolean.TRUE, out.get("truncated"));
        assertEquals(2, ((List<?>) out.get("comments")).size());
    }

    @Test
    void anEmptyListStillSaysTheWorkItemExists() {
        when(service.getWorkItemCommentList(600L, CALLER_ID)).thenReturn(List.of());

        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) tool.execute(Map.of("workItemId", "600"), caller()).data();

        assertEquals(Boolean.TRUE, out.get("hasWorkItem"), "a work item with no comments is not a missing one");
        assertEquals(0, out.get("commentCount"));
        assertEquals(List.of(), out.get("comments"));
    }

    @Test
    void theRouteExtractsTheNumberAndTakesTheStructuredSlot() {
        PmsWorkItemCommentTools.WorkItemCommentsRoute route = new PmsWorkItemCommentTools.WorkItemCommentsRoute();

        assertEquals("list_work_item_comments", route.toolName());
        assertEquals("600", route.args(Map.of("message", "工作项评论 工作项 600")).get("workItemId"));
        assertEquals("602", route.args(Map.of("message", "工作项编号：602 的讨论内容")).get("workItemId"));
        assertEquals("777", route.args(Map.of("targetId", "777")).get("workItemId"),
                "with no words naming an identifier, the structured slot is the only one left");
    }

    @Test
    void theRouteStillNamesTheToolAndGuessesNothing() {
        PmsWorkItemCommentTools.WorkItemCommentsRoute route = new PmsWorkItemCommentTools.WorkItemCommentsRoute();

        assertTrue(route.triggers().contains("工作项评论"));
        assertTrue(route.args(Map.of("message", "你好")).isEmpty(),
                "no identifier means no arguments, not a guessed one");
    }

    @Test
    void theTriggersSteerClearOfTheExistingPmsPhrases() {
        PmsWorkItemCommentTools.WorkItemCommentsRoute mine = new PmsWorkItemCommentTools.WorkItemCommentsRoute();
        List<String> theirs = new java.util.ArrayList<>();
        theirs.addAll(new PmsProjectTools.MyProjectsRoute().triggers());
        theirs.addAll(new PmsProjectTools.MyWorkItemsRoute().triggers());
        theirs.addAll(new PmsWorkItemActivityTools.WorkItemActivitiesRoute().triggers());
        theirs.addAll(new PmsWorkItemWorkLogTools.WorkLogSummaryRoute().triggers());

        for (String trigger : mine.triggers()) {
            for (String existing : theirs) {
                assertFalse(trigger.contains(existing) || existing.contains(trigger),
                        "trigger '" + trigger + "' collides with '" + existing + "'; routes match by contains");
            }
        }
    }

    @Test
    void theFaceDeclaresItsContract() {
        assertEquals("list_work_item_comments", tool.name());
        assertEquals("R1", tool.riskLevel());
        assertEquals(2, tool.parameters().size());
        assertEquals("workItemId", tool.parameters().get(0).name());
    }

    private static Principal caller() {
        return new Principal(CALLER, Principal.ROLE_USER);
    }

    private static List<PmsWorkItemCommentDO> comments(int count) {
        return java.util.stream.IntStream.range(0, count).mapToObj(i -> {
            PmsWorkItemCommentDO comment = new PmsWorkItemCommentDO();
            comment.setId(900L + i);
            comment.setWorkItemId(600L);
            comment.setUserId(CALLER_ID);
            comment.setReplyUserId(7L);
            comment.setMainId(PmsWorkItemCommentDO.MAIN_ID_ROOT);
            comment.setContent("联调评论-" + i);
            comment.setCreateTime(LocalDateTime.of(2026, 11, 7, 9, 0));
            comment.setUpdateTime(LocalDateTime.of(2026, 11, 7, 9, 0));
            return comment;
        }).toList();
    }
}
