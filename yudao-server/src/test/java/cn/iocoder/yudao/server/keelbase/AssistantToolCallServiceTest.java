// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.audit.AuditLog;
import cn.com.keelbase.runtime.audit.AuditLogRepository;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai1.service.session.Ai1SessionService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * <p>The read face answers **reads**, and the trap is why it reads the risk level rather than only
 * `resultType`: a local write is recognisable by its result type, but an external write has no
 * `resultType` at all, so only the R1/R2 split (reads/writes) tells the two external sides apart. The
 * rows the query asks for are the session's terminal tool calls, narrowed to the caller; a
 * non-terminal row and a tool the registry does not know stay out.
 *
 * <p>读面答的是**读**，坑在于它读风险级而不只看 `resultType`：本地写靠结果类型认得出，但外部写根本没有
 * `resultType`，故外部两侧只能靠 R1/R2（读/写）分开。查询要的是该会话的**终态**工具调用、按调用方收窄；
 * 非终态的行、以及注册表不认识的工具都不在答案里。
 */
@SuppressWarnings("unchecked")
class AssistantToolCallServiceTest {

    private static final long CALLER = 7L;
    private static final long SESSION = 11L;

    private Ai1SessionService sessions;
    private AuditLogRepository audit;
    private ToolRegistry tools;
    private AssistantToolCallService service;

    @BeforeEach
    void setUp() {
        sessions = mock(Ai1SessionService.class);
        audit = mock(AuditLogRepository.class);
        tools = mock(ToolRegistry.class);
        service = new AssistantToolCallService(sessions, audit, tools);

        AiTool localRead = mock(AiTool.class);
        when(localRead.name()).thenReturn("crm_customer_list");
        when(localRead.riskLevel()).thenReturn("R1");
        AiTool localWrite = mock(AiTool.class);
        when(localWrite.name()).thenReturn("crm_customer_create");
        when(localWrite.riskLevel()).thenReturn("R3");
        when(localWrite.resultType()).thenReturn("crm_customer");
        AiTool externalRead = mock(AiTool.class);
        when(externalRead.name()).thenReturn("mcp_read");
        when(externalRead.riskLevel()).thenReturn("R1");
        AiTool externalWrite = mock(AiTool.class);
        when(externalWrite.name()).thenReturn("mcp_write");
        when(externalWrite.riskLevel()).thenReturn("R2");
        when(tools.contains("crm_customer_list")).thenReturn(true);
        when(tools.contains("crm_customer_create")).thenReturn(true);
        when(tools.contains("mcp_read")).thenReturn(true);
        when(tools.contains("mcp_write")).thenReturn(true);
        when(tools.require("crm_customer_list")).thenReturn(localRead);
        when(tools.require("crm_customer_create")).thenReturn(localWrite);
        when(tools.require("mcp_read")).thenReturn(externalRead);
        when(tools.require("mcp_write")).thenReturn(externalWrite);
    }

    @Test
    void keepsReadsFromBothSidesAndDropsWritesAndUnknownTools() {
        List<AuditLog> rows = List.of(
                row(107L, "ghost", "executed", false),
                row(106L, "mcp_read", "attempted", false),
                row(105L, "mcp_read", "failed", true),
                row(104L, "mcp_write", "executed", false),
                row(103L, "crm_customer_create", "executed", false),
                row(102L, "crm_customer_list", "executed", false),
                row(101L, "mcp_read", "executed", false));
        when(audit.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(rows));

        List<AssistantToolCallService.ReadCall> found =
                service.listReadCalls(CALLER, SESSION, 10);

        assertEquals(List.of(105L, 102L, 101L), found.stream()
                .map(AssistantToolCallService.ReadCall::id).toList(),
                "the answer is the reads only, newest first");
        assertFalse(found.get(0).success(), "a failed read keeps its own outcome");
        assertEquals("failed", found.get(0).outcome());
        assertTrue(found.get(1).success());
        assertEquals("crm_customer_list", found.get(1).toolName());
        assertEquals("mcp_read", found.get(2).toolName());
        assertTrue(found.get(2).createdAt() != null && !found.get(2).createdAt().isBlank(),
                "the row carries the time the card draws");
    }

    @Test
    void checksTheSessionBelongsToTheCallerBeforeReadingRows() {
        when(audit.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.listReadCalls(CALLER, SESSION, 10);

        verify(sessions).validateSessionMy(CALLER, SESSION);
    }

    @Test
    void clampsThePageInsteadOfServingWhateverWasAsked() {
        when(audit.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);

        service.listReadCalls(CALLER, SESSION, null);
        service.listReadCalls(CALLER, SESSION, 999);
        service.listReadCalls(CALLER, SESSION, 0);

        verify(audit, org.mockito.Mockito.times(3)).findAll(any(Specification.class), page.capture());
        assertEquals(AssistantToolCallService.DEFAULT_LIMIT, page.getAllValues().get(0).getPageSize());
        assertEquals(AssistantToolCallService.MAX_LIMIT, page.getAllValues().get(1).getPageSize());
        assertEquals(1, page.getAllValues().get(2).getPageSize());
    }

    private static AuditLog row(long id, String tool, String outcome, boolean error) {
        AuditLog row = new AuditLog("tool_call", String.valueOf(CALLER), tool + " -> " + outcome,
                "prev", "hash-" + id, error, outcome, tool, String.valueOf(SESSION));
        ReflectionTestUtils.setField(row, "id", id);
        return row;
    }
}
