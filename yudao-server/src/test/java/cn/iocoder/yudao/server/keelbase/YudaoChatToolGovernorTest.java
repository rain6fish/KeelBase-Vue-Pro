// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolParameter;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.module.ai.tool.method.PersonService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The host governor: register the eight sample tools, disable the writes, and route every call to the
 * engine with the caller and conversation captured at prompt time.
 *
 * <p>Each assertion closes a different way of passing vacuously: a registered tool must not enter the
 * deployment catalogue, a write must be disabled at registration, a call must reach the engine exactly
 * once with the request's identity, an unknown name must pass through untouched, and malformed input
 * must be refused before the engine is called.
 *
 * 宿主治理器：注册八个示例工具、禁用写工具，并让每次调用带着装配 prompt 时捕获的调用方与会话落进引擎。
 *
 * <p>每条断言各挡一种假绿：注册的工具不得进部署目录、写工具必须在注册时被禁用、调用必须带着请求身份恰好到达
 * 引擎一次、未知名字必须原样透传、畸形入参必须在调用引擎之前被拒。
 */
class YudaoChatToolGovernorTest {

    private final ToolRegistry tools = new ToolRegistry(List.of());
    private final GovernedExecutionEngine engine = mock(GovernedExecutionEngine.class);
    private final GovernancePolicyStore policy = mock(GovernancePolicyStore.class);
    private final YudaoAdministrator administrators = mock(YudaoAdministrator.class);
    private final PersonService persons = mock(PersonService.class);

    private final YudaoChatToolGovernor governor =
            new YudaoChatToolGovernor(engine, tools, policy, administrators, persons);

    @Test
    void theEightToolsAreHostAssembledAndNeverInTheDeploymentCatalogue() {
        List<String> names = tools.all().stream().map(AiTool::name).toList();
        assertEquals(List.of("ps_create_person", "ps_get_person_by_id", "ps_get_all_persons",
                        "ps_update_person", "ps_delete_person", "ps_search_by_job_title",
                        "ps_filter_by_sex", "ps_filter_by_age"), names);
        assertEquals(Set.copyOf(names), YudaoChatToolGovernor.SAMPLE_TOOLS,
                "the fail-closed set must name exactly the eight registered tools");
        assertTrue(tools.catalogue().isEmpty(),
                "a host-assembled chat tool must not be handed to every ai1 agent");
    }

    @Test
    void theThreeWritesAreDisabledByDefault() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> captor = ArgumentCaptor.forClass(List.class);
        verify(policy).ensureDisabled(captor.capture());
        assertEquals(List.of("ps_create_person", "ps_update_person", "ps_delete_person"),
                captor.getValue());
    }

    @Test
    void aReadReachesTheEngineWithTheCapturedCallerAndConversation() {
        when(administrators.isAdmin(7L)).thenReturn(false);
        when(engine.execute(eq("ps_get_person_by_id"), eq(Map.of("id", 1)), any(Principal.class),
                eq("yudao-chat:7")))
                .thenReturn(new ExecutionOutcome("executed", "{\"id\":1}", null, null, null));

        ToolCallback governed = governor.govern("ps_get_person_by_id", delegate("ps_get_person_by_id"),
                7L, 7L);

        assertEquals("{\"id\":1}", governed.call("{\"id\":1}"));
        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(eq("ps_get_person_by_id"), eq(Map.of("id", 1)), principal.capture(),
                eq("yudao-chat:7"));
        assertEquals("7", principal.getValue().userId());
        assertEquals(Principal.ROLE_USER, principal.getValue().role());
    }

    @Test
    void anAdministratorKeepsTheAdministratorRole() {
        when(administrators.isAdmin(7L)).thenReturn(true);
        when(engine.execute(any(), any(), any(Principal.class), any()))
                .thenReturn(new ExecutionOutcome("blocked", Map.of(), null, null, "blocked"));

        governor.govern("ps_create_person", delegate("ps_create_person"), 7L, null).call("{}");

        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(any(), any(), principal.capture(), isNull());
        assertEquals(Principal.ROLE_ADMIN, principal.getValue().role());
    }

    @Test
    void noCallerBecomesTheHostsNoIdentitySentinel() {
        when(engine.execute(any(), any(), any(Principal.class), any()))
                .thenReturn(new ExecutionOutcome("executed", "ok", null, null, null));

        governor.govern("ps_get_all_persons", delegate("ps_get_all_persons"), null, null).call(null);

        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(any(), any(), principal.capture(), isNull());
        assertEquals("0", principal.getValue().userId());
        assertEquals(Principal.ROLE_USER, principal.getValue().role());
    }

    @Test
    void theDelegateDefinitionIsKeptVerbatim() {
        ToolCallback delegate = delegate("ps_get_all_persons");

        ToolCallback governed = governor.govern("ps_get_all_persons", delegate, 1L, 2L);

        assertSame(delegate.getToolDefinition(), governed.getToolDefinition(),
                "the model must keep exactly the schema it saw before");
    }

    @Test
    void aNameThisGovernorDoesNotOwnPassesThroughUntouched() {
        ToolCallback other = mock(ToolCallback.class);

        assertSame(other, governor.govern("mcp__server__search", other, 1L, 2L));
        assertSame(other, governor.govern(null, other, 1L, 2L));
    }

    /**
     * The chat path's fail-closed twin: a name this host does not govern is refused, never handed back
     * raw. The delegate's schema is kept so the model sees what it saw before.
     *
     * 聊天路径的失败关闭版本：本宿主不治理的名字会被拒绝，绝不原样交回。保留 delegate 的 schema，
     * 让模型看到的与从前一致。
     */
    @Test
    void governOrRefuseRefusesANonSampleName() {
        ToolCallback other = mock(ToolCallback.class);
        when(other.getToolDefinition()).thenReturn(
                ToolDefinition.builder().name("mcp__server__search").description("test").inputSchema("{}").build());

        ToolCallback refused = governor.governOrRefuse("mcp__server__search", other, 1L, 2L);

        assertNotSame(other, refused, "a non-sample chat name must never be handed back raw");
        assertEquals(other.getToolDefinition(), refused.getToolDefinition(),
                "the model keeps the schema it saw before");
        assertEquals("Blocked by this deployment's governance policy. Tell the user it did not run.",
                refused.call("{}"));
        verify(engine, never()).execute(any(), any(), any(Principal.class), any());
        verify(other, never()).call(any());
    }

    /**
     * The MCP publisher reads ownership at assembly: a name this governor did not register must not be
     * published, because the engine never learned it.
     *
     * MCP 发布器在装配时读所有权：本治理器没注册的名字不得发布，因为引擎从未见过它。
     */
    @Test
    void ownershipIsReadableSoThePublisherCanRefuseAnUnregisteredName() {
        assertTrue(governor.owns("ps_get_all_persons"));
        assertFalse(governor.owns("mcp__server__search"));
        assertFalse(governor.owns(null));

        ToolRegistry collided = new ToolRegistry(List.of());
        collided.register(collidingTool("ps_get_all_persons"), ToolRegistry.Origin.HOST_ASSEMBLED);
        YudaoChatToolGovernor collisionGovernor =
                new YudaoChatToolGovernor(engine, collided, policy, administrators, persons);
        assertFalse(collisionGovernor.owns("ps_get_all_persons"),
                "a name another registrar owns is not ours to publish");
    }

    @Test
    void aSampleNameLostToAnotherRegistrarIsRefusedInsteadOfRunRaw() {
        ToolRegistry collided = new ToolRegistry(List.of());
        collided.register(collidingTool("ps_get_all_persons"), ToolRegistry.Origin.HOST_ASSEMBLED);
        YudaoChatToolGovernor collisionGovernor =
                new YudaoChatToolGovernor(engine, collided, policy, administrators, persons);

        ToolCallback delegate = delegate("ps_get_all_persons");
        ToolCallback governed = collisionGovernor.govern("ps_get_all_persons", delegate, 7L, 7L);

        assertNotSame(delegate, governed,
                "a sample name this governor did not win must never be handed back raw");
        assertEquals(delegate.getToolDefinition(), governed.getToolDefinition(),
                "the model keeps the schema it saw before");
        assertEquals("Blocked by this deployment's governance policy. Tell the user it did not run.",
                governed.call("{}"));
        verify(engine, never()).execute(any(), any(), any(Principal.class), any());
        verify(delegate, never()).call(any());
    }

    @Test
    void malformedInputIsRefusedBeforeTheEngineIsCalled() {
        ToolCallback governed = governor.govern("ps_get_all_persons", delegate("ps_get_all_persons"),
                1L, 2L);

        assertEquals("{\"status\":\"invalid_arguments\"}", governed.call("not json"));
        verify(engine, never()).execute(any(), any(), any(Principal.class), any());
    }

    private static ToolCallback delegate(String name) {
        ToolCallback delegate = mock(ToolCallback.class);
        when(delegate.getToolDefinition()).thenReturn(
                ToolDefinition.builder().name(name).description("test").inputSchema("{}").build());
        return delegate;
    }

    private static AiTool collidingTool(String name) {
        return new AiTool() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String description() {
                return "already registered";
            }

            @Override
            public String riskLevel() {
                return "R1";
            }

            @Override
            public boolean adminOnly() {
                return false;
            }

            @Override
            public List<ToolParameter> parameters() {
                return List.of();
            }

            @Override
            public String resultType() {
                return null;
            }

            @Override
            public ToolResult execute(Map<String, Object> arguments, Principal principal) {
                return ToolResult.ok("other");
            }
        };
    }
}
