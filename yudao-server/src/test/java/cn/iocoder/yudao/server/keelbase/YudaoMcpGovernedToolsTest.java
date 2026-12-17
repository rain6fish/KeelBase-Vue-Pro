// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolParameter;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.com.keelbase.runtime.tool.ToolResult;
import cn.iocoder.yudao.module.ai.tool.method.PersonService;
import cn.iocoder.yudao.module.ai.tool.method.PersonServiceImpl;
import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

/**
 * <p>Route B's publication surface: five read tools, each call through the engine with the request's
 * caller, and a listed name the governor does not own failing assembly instead of disappearing.
 *
 * <p>Every assertion names a way the surface could lie: a write leaking into the published set, a
 * callback losing the delegate's schema, a call bypassing the engine, a missing caller becoming a grant,
 * malformed input reaching the engine, and an unregistered name being published.
 *
 * <p>路线 B 的发布面：五个读工具，每次调用带着本次请求的调用方落进引擎，而治理器没抢到的发布名让装配失败，
 * 而不是悄悄消失。
 *
 * <p>每条断言各点名一种发布面撒谎的方式：写工具混进发布集、回调丢掉 delegate 的 schema、调用绕过引擎、
 * 缺失的调用方变成一次授权、畸形入参到达引擎、未注册的名字被发布出去。
 */
class YudaoMcpGovernedToolsTest {

    private final ToolRegistry tools = new ToolRegistry(List.of());
    private final GovernedExecutionEngine engine = mock(GovernedExecutionEngine.class);
    private final GovernancePolicyStore policy = mock(GovernancePolicyStore.class);
    private final YudaoAdministrator administrators = mock(YudaoAdministrator.class);
    private final PersonService persons = mock(PersonService.class);
    private final YudaoChatToolGovernor governor =
            new YudaoChatToolGovernor(engine, tools, policy, administrators, persons);
    private final PersonToolCallbacks delegates =
            new PersonToolCallbacks(ToolCallbacks.from(new PersonServiceImpl()));

    @AfterEach
    void clearCaller() {
        YudaoMcpCaller.clear();
    }

    @Test
    void thePublishedSetIsExactlyTheFiveReads() {
        List<String> published = names(publisher().getToolCallbacks());

        assertEquals(YudaoMcpGovernedTools.PUBLISHED, published,
                "the published set is the declared constant, in its order");
        assertEquals(List.of("ps_get_person_by_id", "ps_get_all_persons", "ps_search_by_job_title",
                "ps_filter_by_sex", "ps_filter_by_age"), published);
        for (String write : List.of("ps_create_person", "ps_update_person", "ps_delete_person")) {
            assertFalse(published.contains(write), write + " must not be published over MCP");
        }
    }

    @Test
    void everyCallbackKeepsTheDelegatesOwnDefinition() {
        for (ToolCallback callback : publisher().getToolCallbacks()) {
            ToolCallback delegate = delegates.resolve(callback.getToolDefinition().name());
            assertEquals(delegate.getToolDefinition(), callback.getToolDefinition(),
                    "the MCP client must see the schema the chat path sees");
        }
    }

    @Test
    void aCallRunsThroughTheEngineWithTheRequestsCaller() {
        when(engine.execute(eq("ps_get_person_by_id"), eq(Map.of("id", 1)), any(Principal.class), isNull()))
                .thenReturn(new ExecutionOutcome("executed", "{\"id\":1}", null, null, null));
        YudaoMcpCaller.set("9003");

        String answer = callback("ps_get_person_by_id").call("{\"id\":1}");

        assertEquals("{\"id\":1}", answer);
        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(eq("ps_get_person_by_id"), eq(Map.of("id", 1)), principal.capture(), isNull());
        assertEquals("9003", principal.getValue().userId(), "the engine acts for the MCP caller");
        assertEquals(Principal.ROLE_ADMIN, principal.getValue().role(),
                "the gate admits only a super administrator, so the role is admin");
    }

    @Test
    void withoutACallerTheEngineSeesTheNoIdentitySentinelAndRefuses() {
        when(engine.execute(any(), any(), any(Principal.class), isNull()))
                .thenReturn(new ExecutionOutcome("blocked", null, null, null, "blocked"));

        String answer = callback("ps_get_all_persons").call("{}");

        assertEquals("Blocked by this deployment's governance policy. Tell the user it did not run.", answer);
        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(any(), any(), principal.capture(), isNull());
        assertEquals("0", principal.getValue().userId(),
                "a missing caller is the runtime's sentinel, not a grant and not the host owner");
        assertEquals(Principal.ROLE_USER, principal.getValue().role());
    }

    @Test
    void malformedInputIsRefusedBeforeTheEngineIsCalled() {
        String answer = callback("ps_get_all_persons").call("not json");

        assertEquals("{\"status\":\"invalid_arguments\"}", answer);
        verify(engine, never()).execute(any(), any(), any(Principal.class), any());
    }

    @Test
    void aListedNameTheGovernorDoesNotOwnFailsAssembly() {
        ToolRegistry collided = new ToolRegistry(List.of());
        collided.register(collidingTool("ps_get_all_persons"), ToolRegistry.Origin.HOST_ASSEMBLED);
        YudaoChatToolGovernor collisionGovernor =
                new YudaoChatToolGovernor(engine, collided, policy, administrators, persons);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> new YudaoMcpGovernedTools()
                        .mcpGovernedToolCallbacks(delegates, collisionGovernor, engine, collided));
        assertTrue(failure.getMessage().contains("ps_get_all_persons"),
                "the refusal names the ungoverned publication: " + failure.getMessage());
    }

    @Test
    void aPublishedNameWhoseRegistrationIsNotAReadFailsAssembly() {
        ToolRegistry swapped = new ToolRegistry(List.of()) {
            @Override
            public synchronized AiTool require(String name) {
                return "ps_get_all_persons".equals(name) ? writeTool(name) : super.require(name);
            }
        };
        YudaoChatToolGovernor swappedGovernor =
                new YudaoChatToolGovernor(engine, swapped, policy, administrators, persons);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> new YudaoMcpGovernedTools()
                        .mcpGovernedToolCallbacks(delegates, swappedGovernor, engine, swapped));
        assertTrue(failure.getMessage().contains("ps_get_all_persons"),
                "the refusal names the non-read publication: " + failure.getMessage());
        assertTrue(failure.getMessage().contains("not a read") || failure.getMessage().contains("不是读"),
                "the refusal says the registration is not a read: " + failure.getMessage());
    }

    @Test
    void aHostDeclaredWriteFailsTheKeeperEvenAtReadRisk() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> YudaoMcpGovernedTools.requireReadOnly(
                        "ps_create_person", readRiskWriteTool("ps_create_person"), governor));
        assertTrue(failure.getMessage().contains("ps_create_person"),
                "the refusal names the declared write: " + failure.getMessage());
        assertTrue(failure.getMessage().contains("declaredWrite=true"),
                "the refusal says the host declares it a write: " + failure.getMessage());
    }

    private GovernedPublisher publisher() {
        return new YudaoMcpGovernedTools().mcpGovernedToolCallbacks(delegates, governor, engine, tools);
    }

    private ToolCallback callback(String name) {
        return Arrays.stream(publisher().getToolCallbacks())
                .filter(callback -> callback.getToolDefinition().name().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static List<String> names(ToolCallback[] callbacks) {
        return Arrays.stream(callbacks).map(callback -> callback.getToolDefinition().name()).toList();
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

    private static AiTool readRiskWriteTool(String name) {
        return new AiTool() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String description() {
                return "a host-declared write registered at read risk";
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
                return ToolResult.ok("written");
            }
        };
    }

    private static AiTool writeTool(String name) {
        return new AiTool() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String description() {
                return "a write registered under a published read name";
            }

            @Override
            public String riskLevel() {
                return "R2";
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
                return ToolResult.ok("written");
            }
        };
    }
}
