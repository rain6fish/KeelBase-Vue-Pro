// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.system.dal.dataobject.notify.NotifyMessageDO;
import cn.iocoder.yudao.module.system.service.notify.NotifyMessageService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * <p>The four things the in-app message face does: list (scoped to the caller's own pair of id and
 * type), read one (another's reads as a failure rather than as empty), mark read (the number of rows
 * that actually changed is carried back), and mark all read (the mailbox's before record is a count
 * plus a bounded, newest-first id sample, and the after side says what the count became).
 *
 * 站内信工具面的四件事：**列**（只列调用方自己的那一对 id + 类型）、**读一条**（别人的读成失败而不是空）、
 * **标已读**（改了几行如实带出来）、**全部标已读**（信箱的改前记录是计数加一个有界、最新优先的 id 样本，
 * 改后一侧说明计数变成了多少）。
 */
class SystemNotifyMessageToolsTest {

    private static final String CALLER = "42";
    private static final long CALLER_ID = 42L;

    private NotifyMessageService service;
    private SystemNotifyMessageTools.ListTool listTool;
    private SystemNotifyMessageTools.GetTool getTool;
    private SystemNotifyMessageTools.MarkReadTool markReadTool;
    private SystemNotifyMessageTools.MarkAllReadTool markAllReadTool;

    @BeforeEach
    void setUp() {
        service = mock(NotifyMessageService.class);
        listTool = new SystemNotifyMessageTools.ListTool(service);
        getTool = new SystemNotifyMessageTools.GetTool(service);
        markReadTool = new SystemNotifyMessageTools.MarkReadTool(service);
        markAllReadTool = new SystemNotifyMessageTools.MarkAllReadTool(service);
    }

    @Test
    void theListIsScopedToTheCallerAndProjectsFiveFields() {
        NotifyMessageDO row = message(1L);
        when(service.getMyMyNotifyMessagePage(any(), eq(CALLER_ID), any()))
                .thenReturn(new PageResult<>(List.of(row), 1L));

        ToolResult result = listTool.execute(Map.of(), caller());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.data();
        assertEquals(1, rows.size());
        assertEquals(List.of("id", "templateCode", "templateType", "readStatus", "createTime"),
                List.copyOf(rows.get(0).keySet()), "the content of a message never leaves");
    }

    @Test
    void aMessageThatIsNotTheCallersReadsAsAFailure() {
        when(service.getNotifyMessage(9L)).thenReturn(null);

        ToolResult result = getTool.execute(Map.of("id", 9), caller());

        assertFalse(result.success());
        assertEquals("no message readable for this caller", result.error(),
                "not yours and not there answer the same, and it is not an empty success");
    }

    @Test
    void aMessageTheCallerCanReadIsProjected() {
        when(service.getNotifyMessage(9L)).thenReturn(message(9L));

        ToolResult result = getTool.execute(Map.of("id", 9), caller());

        assertTrue(result.success());
        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) result.data();
        assertEquals(9L, out.get("id"));
        assertTrue(out.containsKey("readStatus"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void markingReadCarriesBackHowManyRowsChangedAndThePriorStatus() {
        when(service.getNotifyMessage(9L)).thenReturn(message(9L));
        when(service.updateNotifyMessageRead(any(), eq(CALLER_ID), any())).thenReturn(1);

        ToolResult result = markReadTool.execute(Map.of("id", 9), caller());

        assertTrue(result.success());
        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) result.data();
        assertEquals(9L, out.get("id"));
        assertEquals(1, out.get("changed"));
        // The snapshot names the state **before** the write — the message is unread in it — and not the
        // state the write left behind. Both halves are asserted: either alone passes vacuously.
        //
        // 快照点名的是**写之前**的状态——信在里头是未读的——而不是这次写留下的状态。两半都要断：任一半单独都能空过。
        Map<String, Object> before = JsonUtils.parseObject(result.beforeSnapshot(), Map.class);
        assertEquals(Boolean.FALSE, before.get("readStatus"), "the ledger keeps the prior readStatus");
        assertNull(before.get("readTime"), "an unread message has no readTime to keep");

        ArgumentCaptor<List<Long>> ids = ArgumentCaptor.forClass(List.class);
        verify(service).updateNotifyMessageRead(ids.capture(), eq(CALLER_ID), any());
        assertEquals(List.of(9L), ids.getValue());
        // The snapshot is read **before** the write; read afterwards it would record the new state.
        // 快照在写**之前**读出；写在之后再读，记下的就会是新状态。
        var ordered = inOrder(service);
        ordered.verify(service).getNotifyMessage(9L);
        ordered.verify(service).updateNotifyMessageRead(any(), eq(CALLER_ID), any());
    }

    @Test
    void anotherCallersMessageContributesNoBeforeSnapshot() {
        // `getNotifyMessage` is the module's one unscoped read, and the governance advice hands back a
        // row that is not the caller's as **nothing** — so `null` here is what the tool actually sees
        // for another subject's message. Nothing of that row may reach the snapshot.
        //
        // `getNotifyMessage` 是本模块唯一不收束的读，而治理通知把不是调用方的行作为**什么都不**交回——故这里的
        // `null` 正是工具对另一个主体消息实际看到的。那一行的任何东西都不得进入快照。
        when(service.getNotifyMessage(9L)).thenReturn(null);
        when(service.updateNotifyMessageRead(any(), eq(CALLER_ID), any())).thenReturn(0);

        ToolResult result = markReadTool.execute(Map.of("id", 9), caller());

        assertTrue(result.success());
        assertNull(result.beforeSnapshot(), "another subject's row is not read into the ledger");
        // The write still runs — the module's own filter is what makes it a no-op — so the tool keeps
        // its old observable behaviour on this path.
        //
        // 写仍然照跑——让它成为 no-op 的是模块自己的过滤——故工具在这条路上保持原样可观测行为。
        verify(service).updateNotifyMessageRead(eq(List.of(9L)), eq(CALLER_ID), any());
    }

    /**
     * The mailbox's before record, on a mailbox the sample covers whole: the count, the newest-first
     * ids, and a truncation flag that is false. The after side carries the re-read count. Privacy is
     * asserted on the same JSON: an id sample is not a message, so no template content or params may
     * ride along.
     *
     * 信箱的改前记录，跑在样本能覆盖全的安静信箱上：计数、最新优先的 id、以及为 false 的截断标志。改后一侧
     * 带重读的计数。脱敏在同一个 JSON 上断：id 样本不是消息，故模板内容与参数一样都不得捎带出去。
     */
    @Test
    @SuppressWarnings("unchecked")
    void markingAllReadKeepsTheMailboxBeforeAndTheAfterCount() {
        when(service.getUnreadNotifyMessageCount(eq(CALLER_ID), any())).thenReturn(3L, 0L);
        when(service.getUnreadNotifyMessageList(eq(CALLER_ID), any(), any()))
                .thenReturn(List.of(message(7L), message(6L), message(5L)));
        when(service.updateAllNotifyMessageRead(eq(CALLER_ID), any())).thenReturn(3);

        ToolResult result = markAllReadTool.execute(Map.of("requestedAt", "2026-12-15T09:30:00Z"), caller());

        assertTrue(result.success());
        Map<String, Object> out = (Map<String, Object>) result.data();
        assertEquals(3, out.get("changed"));
        assertEquals(0L, ((Number) out.get("unreadAfter")).longValue(),
                "the after side is recorded, not left blank");

        Map<String, Object> before = JsonUtils.parseObject(result.beforeSnapshot(), Map.class);
        assertEquals(3, ((Number) before.get("unreadCount")).intValue());
        assertEquals(List.of(7, 6, 5),
                ((List<Number>) before.get("firstIds")).stream().map(Number::intValue).toList(),
                "newest-first ids, as the read returns them");
        assertEquals(Boolean.FALSE, before.get("idsTruncated"), "a sample the count fits is not truncated");
        assertFalse(result.beforeSnapshot().contains("templateContent"), "the sample carries ids, not messages");
        assertFalse(result.beforeSnapshot().contains("templateParams"), "the sample carries ids, not messages");

        // Read, then write, then re-read — a snapshot taken after the write would report a mailbox that
        // is already empty, which is the one thing it must not say.
        // 读、写、再读——写在之后再取的快照会报一个已经清空的信箱，而那正是它绝不能说的话。
        var ordered = inOrder(service);
        ordered.verify(service).getUnreadNotifyMessageCount(eq(CALLER_ID), any());
        ordered.verify(service).getUnreadNotifyMessageList(eq(CALLER_ID), any(), any());
        ordered.verify(service).updateAllNotifyMessageRead(eq(CALLER_ID), any());
        ordered.verify(service).getUnreadNotifyMessageCount(eq(CALLER_ID), any());
    }

    /**
     * The other half of the shape: thirty unread, a list capped at twenty, and the flag that says the
     * sample is not the whole set. The cap is asserted on the call itself, not inferred from the size.
     *
     * 形状的另一半：三十条未读、列表封顶二十、以及那个说明样本不是全集的标志。上限在调用本身上断言，
     * 不由返回的条数反推。
     */
    @Test
    @SuppressWarnings("unchecked")
    void aSampleOverTheCapIsMarkedTruncated() {
        List<NotifyMessageDO> twenty = new ArrayList<>();
        for (int id = 20; id >= 1; id -= 1) {
            twenty.add(message(id));
        }
        when(service.getUnreadNotifyMessageCount(eq(CALLER_ID), any())).thenReturn(30L, 7L);
        when(service.getUnreadNotifyMessageList(eq(CALLER_ID), any(), any())).thenReturn(twenty);
        when(service.updateAllNotifyMessageRead(eq(CALLER_ID), any())).thenReturn(30);

        ToolResult result = markAllReadTool.execute(Map.of("requestedAt", "2026-12-15T09:30:00Z"), caller());

        assertTrue(result.success());
        Map<String, Object> out = (Map<String, Object>) result.data();
        assertEquals(7L, ((Number) out.get("unreadAfter")).longValue(),
                "the after side is the re-read, not the pre-write count");

        Map<String, Object> before = JsonUtils.parseObject(result.beforeSnapshot(), Map.class);
        assertEquals(30, ((Number) before.get("unreadCount")).intValue());
        assertEquals(20, ((List<?>) before.get("firstIds")).size());
        assertEquals(Boolean.TRUE, before.get("idsTruncated"), "30 unread over a 20-row sample is truncated");

        ArgumentCaptor<Integer> cap = ArgumentCaptor.forClass(Integer.class);
        verify(service).getUnreadNotifyMessageList(eq(CALLER_ID), any(), cap.capture());
        assertEquals(SystemNotifyMessageTools.SAMPLE_SIZE, cap.getValue());
    }

    @Test
    void bothMarkReadToolsDeclareNoRevokePath() {
        assertEquals("none", markReadTool.revokeClass(),
                "no compensator is registered for system_notify_message, and the unread flag cannot be put back");
        assertEquals("none", markAllReadTool.revokeClass(),
                "no compensator claims notify_mailbox, and the unread flags cannot be put back");
    }

    @Test
    void theFacesDeclareTheirContract() {
        assertEquals("list_my_notify_messages", listTool.name());
        assertEquals("R1", listTool.riskLevel());
        assertEquals("get_notify_message", getTool.name());
        assertEquals("R1", getTool.riskLevel());
        assertEquals("mark_notify_message_read", markReadTool.name());
        assertEquals("R3", markReadTool.riskLevel());
        assertEquals("system_notify_message", markReadTool.resultType());
        assertEquals("mark_all_notify_messages_read", markAllReadTool.name());
        assertEquals("R3", markAllReadTool.riskLevel());
        assertEquals("notify_mailbox", markAllReadTool.resultType());
    }

    private static NotifyMessageDO message(long id) {
        NotifyMessageDO row = new NotifyMessageDO();
        row.setId(id);
        row.setTemplateCode("tpl");
        row.setTemplateType(1);
        row.setReadStatus(false);
        row.setCreateTime(LocalDateTime.of(2026, 10, 22, 9, 0));
        return row;
    }

    private static Principal caller() {
        return new Principal(CALLER, Principal.ROLE_USER);
    }
}
