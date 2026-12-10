// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.audit.AuditChainHead;
import cn.com.keelbase.runtime.audit.AuditChainHeadRepository;
import cn.com.keelbase.runtime.audit.AuditLog;
import cn.com.keelbase.runtime.audit.AuditLogRepository;
import cn.com.keelbase.runtime.audit.AuditService;
import cn.com.keelbase.runtime.domain.FollowUpRepository;
import cn.com.keelbase.runtime.effect.SideEffectRepository;
import cn.com.keelbase.runtime.effect.SideEffectService;
import cn.com.keelbase.runtime.effect.WriteClaimRepository;
import cn.com.keelbase.runtime.effect.WriteClaimService;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.ConfirmationRequestRepository;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.governance.ConfirmationWatchers;
import cn.com.keelbase.runtime.governance.GovernancePolicyHistoryRepository;
import cn.com.keelbase.runtime.governance.GovernancePolicyRepository;
import cn.com.keelbase.runtime.governance.GovernancePolicyRow;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.governance.GovernanceService;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai.framework.ai.config.AiAutoConfiguration;
import cn.iocoder.yudao.module.ai.framework.ai.core.YudaoToolCallbackResolver;
import cn.iocoder.yudao.module.ai.tool.method.PersonService;
import cn.iocoder.yudao.module.ai.tool.method.PersonServiceImpl;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.core.env.MapPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The chat path in a real Spring context, with a real engine, policy store and audit chain.
 *
 * <p>The engine collaborators are wired for real — {@link GovernanceService},
 * {@link GovernancePolicyStore}, {@link AuditService} — while the JPA repositories they sit on are
 * mocked in memory, because this test is about governance and not about a database. That is enough to
 * evidence the two claims the design makes: a read passes the gate and leaves audit rows, and a write
 * is refused by the default policy before its body can touch the store.
 *
 * <p>The MCP-on and MCP-off contexts are asserted side by side: the same eight tools register, the
 * deployment catalogue stays empty, the resolved callback is governed either way, and the MCP-enabled
 * context still publishes no tool.
 *
 * 真实 Spring 上下文里的聊天路径，带真实的引擎、策略库与审计链。
 *
 * <p>引擎的协作者是**真实**的 —— {@link GovernanceService}、{@link GovernancePolicyStore}、
 * {@link AuditService} —— 它们下面的 JPA 仓库用内存 mock，因为这里测的是治理、不是数据库。这已足够证明设计件的
 * 两条主张：读过闸并留下审计行；写在执行体碰到存储之前就被默认策略挡住。
 *
 * <p>开/关 MCP 的两个上下文并排断言：八个工具同样注册、部署目录同样为空、解析出的回调同样受治理，而开 MCP 的
 * 上下文仍不发布任何工具。
 */
class YudaoChatToolGovernorContextTest {

    private static final ResolvableType LIST_OF_TOOL_CALLBACKS =
            ResolvableType.forClassWithGenerics(List.class, ToolCallback.class);

    @Test
    void aReadRunsAndLeavesAuditRowsWhileAWriteIsBlockedAndNeverRuns() {
        try (Runtime runtime = refresh(true)) {
            YudaoToolCallbackResolver resolver = runtime.context.getBean(YudaoToolCallbackResolver.class);
            YudaoChatToolGovernor governor = runtime.context.getBean(YudaoChatToolGovernor.class);

            ToolCallback read = governor.govern("ps_get_person_by_id",
                    resolver.resolve("ps_get_person_by_id"), 7L, 7L);
            String data = read.call("{\"id\":1}");
            assertTrue(data.contains("Fons"),
                    "the read must return the person it found, not an empty result");

            assertEquals(2, runtime.written.size(),
                    "a read leaves an attempt row and an executed row on the chain");
            assertEquals("ps_get_person_by_id", runtime.written.get(0).getTool());
            assertEquals("yudao-chat:7", runtime.written.get(0).getConversationId());
            assertEquals("7", runtime.written.get(0).getUserId());
            assertEquals("executed", runtime.written.get(1).getOutcome());

            PersonService persons = runtime.context.getBean(PersonService.class);
            int before = persons.getAllPersons().size();
            ToolCallback write = governor.govern("ps_create_person",
                    resolver.resolve("ps_create_person"), 7L, 7L);
            String refused = write.call("{\"personData\":{\"id\":0,\"firstName\":\"New\","
                    + "\"lastName\":\"Person\",\"email\":\"new@example.com\",\"sex\":\"Female\","
                    + "\"ipAddress\":\"1 New Street\",\"jobTitle\":\"Tester\",\"age\":30}}");

            assertEquals("Blocked by this deployment's governance policy. "
                    + "Tell the user it did not run.", refused);
            assertEquals(before, persons.getAllPersons().size(),
                    "a blocked write must not reach the in-memory store");
            assertEquals(3, runtime.written.size(), "the blocked call leaves exactly one audit row");
            assertEquals("ps_create_person", runtime.written.get(2).getTool());
            assertEquals("blocked", runtime.written.get(2).getOutcome());
            assertEquals("yudao-chat:7", runtime.written.get(2).getConversationId());
        }
    }

    @Test
    void mcpOnAndOffAssembleTheSameGovernedChatPath() {
        for (boolean mcpEnabled : new boolean[]{true, false}) {
            try (Runtime runtime = refresh(mcpEnabled)) {
                assertEquals(8, runtime.tools.all().size(),
                        "the chat path keeps its eight sample tools with MCP " + (mcpEnabled ? "on" : "off"));
                assertTrue(runtime.tools.catalogue().isEmpty(),
                        "host-assembled chat tools must never enter the deployment catalogue");

                ToolCallback resolved = runtime.context.getBean(YudaoToolCallbackResolver.class)
                        .resolve("ps_get_all_persons");
                assertNotNull(resolved);
                ToolCallback governed = runtime.context.getBean(YudaoChatToolGovernor.class)
                        .govern("ps_get_all_persons", resolved, 1L, 2L);
                assertNotSame(resolved, governed, "the resolved callback must be wrapped");
                assertEquals(resolved.getToolDefinition().name(), governed.getToolDefinition().name());

                int publishedLists = runtime.context.getBeanNamesForType(LIST_OF_TOOL_CALLBACKS).length;
                assertEquals(mcpEnabled ? 0 : 1, publishedLists,
                        "with MCP on the host publishes no tool list; with it off the sample list stays");
                if (mcpEnabled) {
                    assertEquals(0, runtime.context.getBeanNamesForType(ToolCallback.class).length,
                            "no single ToolCallback bean may exist while the MCP server is on");
                }
            }
        }
    }

    private static Runtime refresh(boolean mcpEnabled) {
        List<AuditLog> written = new ArrayList<>();

        AuditLogRepository auditLogs = mock(AuditLogRepository.class);
        when(auditLogs.save(any(AuditLog.class))).thenAnswer(invocation -> {
            AuditLog row = invocation.getArgument(0);
            written.add(row);
            return row;
        });
        when(auditLogs.findTopByOrderByIdDesc()).thenAnswer(invocation -> written.isEmpty()
                ? Optional.empty() : Optional.of(written.get(written.size() - 1)));

        AuditChainHeadRepository heads = mock(AuditChainHeadRepository.class);
        when(heads.lockById(AuditChainHead.SINGLETON))
                .thenReturn(Optional.of(new AuditChainHead(AuditChainHead.SINGLETON)));

        AtomicReference<GovernancePolicyRow> policyRow = new AtomicReference<>();
        GovernancePolicyRepository policyRows = mock(GovernancePolicyRepository.class);
        when(policyRows.findAll()).thenAnswer(invocation -> policyRow.get() == null
                ? List.of() : List.of(policyRow.get()));
        when(policyRows.save(any(GovernancePolicyRow.class))).thenAnswer(invocation -> {
            GovernancePolicyRow row = invocation.getArgument(0);
            policyRow.set(row);
            return row;
        });
        GovernancePolicyHistoryRepository history = mock(GovernancePolicyHistoryRepository.class);
        when(history.findFirstByOrderByIdDesc()).thenReturn(Optional.empty());
        when(history.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ToolRegistry tools = new ToolRegistry(List.of());
        GovernancePolicyStore policy = new GovernancePolicyStore(policyRows, history, tools);
        AuditService audit = new AuditService(auditLogs, heads, policy, "chat-governance-context");
        GovernanceService governance = new GovernanceService(policy);
        ConfirmationStore confirmations =
                new ConfirmationStore(mock(ConfirmationRequestRepository.class));
        SideEffectService effects = new SideEffectService(mock(SideEffectRepository.class),
                mock(FollowUpRepository.class), audit);
        WriteClaimService claims = new WriteClaimService(mock(WriteClaimRepository.class));
        GovernedExecutionEngine engine = new GovernedExecutionEngine(tools, governance, confirmations,
                effects, claims, audit, new ConfirmationWatchers());

        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("chat-governance",
                Map.of("spring.ai.mcp.server.enabled", Boolean.toString(mcpEnabled))));
        context.getBeanFactory().registerSingleton("chatToolRegistry", tools);
        context.getBeanFactory().registerSingleton("chatExecutionEngine", engine);
        context.getBeanFactory().registerSingleton("chatPolicyStore", policy);
        context.getBeanFactory().registerSingleton("chatAdministrators", mock(YudaoAdministrator.class));
        context.register(AiAutoConfiguration.class, PersonServiceImpl.class,
                YudaoToolCallbackResolver.class, YudaoChatToolGovernor.class, EmptyResolverConfig.class);
        context.refresh();
        return new Runtime(context, tools, written);
    }

    private record Runtime(AnnotationConfigApplicationContext context, ToolRegistry tools,
                           List<AuditLog> written) implements AutoCloseable {

        @Override
        public void close() {
            context.close();
        }
    }

    @Configuration
    static class EmptyResolverConfig {

        @Bean
        ToolCallbackResolver emptyResolver() {
            return toolName -> null;
        }
    }
}
