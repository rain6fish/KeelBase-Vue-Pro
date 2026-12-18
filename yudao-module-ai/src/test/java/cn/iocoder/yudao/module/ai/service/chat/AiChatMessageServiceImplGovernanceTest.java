package cn.iocoder.yudao.module.ai.service.chat;

import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.ai.dal.dataobject.model.AiChatRoleDO;
import cn.iocoder.yudao.module.ai.dal.dataobject.model.AiModelDO;
import cn.iocoder.yudao.module.ai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.ai.dal.mysql.chat.AiChatMessageMapper;
import cn.iocoder.yudao.module.ai.controller.admin.chat.vo.message.AiChatMessageSendReqVO;
import cn.iocoder.yudao.module.ai.framework.ai.core.ChatToolGovernor;
import cn.iocoder.yudao.module.ai.framework.ai.core.YudaoToolCallbackResolver;
import cn.iocoder.yudao.module.ai.service.knowledge.AiKnowledgeDocumentService;
import cn.iocoder.yudao.module.ai.service.knowledge.AiKnowledgeSegmentService;
import cn.iocoder.yudao.module.ai.service.model.AiChatRoleService;
import cn.iocoder.yudao.module.ai.service.model.AiModelService;
import cn.iocoder.yudao.module.ai.service.model.AiToolService;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The module seam: a resolved chat callback is wrapped with the request's identity and conversation.
 *
 * <p>The module knows nothing about KeelBase, so this test stands at the {@link ChatToolGovernor}
 * boundary: it proves the service passes the name, delegate, caller and conversation that only the
 * prompt-assembly thread still holds, and that a context without a governor keeps the callback it
 * always had. The engine behaviour itself is the host governor's test.
 *
 * 模块这一侧的缝：解析出的聊天回调带着请求的身份与会话号被包装。
 *
 * <p>模块对 KeelBase 一无所知，故本测试停在 {@link ChatToolGovernor} 边界：证明 service 把只有装配 prompt 的
 * 那条线程才还拿得到的东西 —— 名字、delegate、调用方、会话号 —— 传了过去；以及没有治理器的上下文拿到的仍是
 * 一贯的回调。引擎行为本身由宿主的治理器测试负责。
 */
class AiChatMessageServiceImplGovernanceTest {

    @Test
    void thePromptCarriesTheGovernedCallbackAndTheRequestIdentity() throws Exception {
        Fixtures f = new Fixtures();
        try (AnnotationConfigApplicationContext context = refresh(f, true)) {
            Prompt prompt = buildPrompt(context.getBean(AiChatMessageServiceImpl.class), 7L, 99L);

            List<ToolCallback> callbacks = ((ToolCallingChatOptions) prompt.getOptions()).getToolCallbacks();
            assertEquals(List.of(f.wrapped), callbacks,
                    "the prompt must carry the governed callback, not the raw one");
            verify(f.governor).governOrRefuse("ps_get_all_persons", f.delegate, 7L, 99L);
        }
    }

    @Test
    void withoutAGovernorTheResolvedCallbackIsUnchanged() throws Exception {
        Fixtures f = new Fixtures();
        f.wrapped = null;
        try (AnnotationConfigApplicationContext context = refresh(f, false)) {
            List<ToolCallback> callbacks = callbacks(
                    context.getBean(AiChatMessageServiceImpl.class), 7L, 99L);

            assertEquals(1, callbacks.size());
            assertSame(f.delegate, callbacks.get(0),
                    "a module-only context must keep the callback it resolved");
        }
    }

    /**
     * The MCP-client path: every callback is wrapped with the request's identity and conversation,
     * never appended raw. The seam is exercised directly because the provider is built inside the
     * service.
     *
     * MCP 客户端路径：每个回调都带着请求身份与会话号被包装，绝不原样追加。由于 provider 在 service
     * 内部构建，这里直接测这条缝。
     */
    @Test
    void mcpCallbacksAreGovernedOrRefused() throws Exception {
        Fixtures f = new Fixtures();
        try (AnnotationConfigApplicationContext context = refresh(f, true)) {
            AiChatMessageServiceImpl service = context.getBean(AiChatMessageServiceImpl.class);
            ToolCallback raw = mock(ToolCallback.class);
            when(raw.getToolDefinition()).thenReturn(
                    ToolDefinition.builder().name("mcp__filesystem__search")
                            .description("search").inputSchema("{}").build());
            when(f.governor.governOrRefuse("mcp__filesystem__search", raw, 7L, 99L))
                    .thenReturn(f.wrapped);

            Method govern = AiChatMessageServiceImpl.class.getDeclaredMethod("governMcpCallbacks",
                    ToolCallback[].class, Long.class, Long.class);
            govern.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<ToolCallback> callbacks = (List<ToolCallback>) govern.invoke(
                    service, new ToolCallback[]{raw}, 7L, 99L);

            assertEquals(List.of(f.wrapped), callbacks,
                    "an MCP callback must be governed or refused, never appended raw");
            assertNotSame(raw, callbacks.get(0));
            verify(f.governor).governOrRefuse("mcp__filesystem__search", raw, 7L, 99L);
        }
    }

    @Test
    void mcpCallbacksFromTheRoleBranchAreAppendedGoverned() throws Exception {
        Fixtures f = new Fixtures();
        try (AnnotationConfigApplicationContext context = refresh(f, true)) {
            AiChatMessageServiceImpl service = context.getBean(AiChatMessageServiceImpl.class);
            AiChatRoleDO role = new AiChatRoleDO();
            role.setMcpClientNames(List.of("filesystem"));
            when(f.chatRoleService.getChatRole(1L)).thenReturn(role);

            McpSyncClient client = mock(McpSyncClient.class);
            McpSchema.Implementation info = mock(McpSchema.Implementation.class);
            when(info.name()).thenReturn("mcp - filesystem");
            when(client.getClientInfo()).thenReturn(info);
            setField(service, "mcpClients", List.of(client));
            setField(service, "mcpClientName", "mcp");

            ToolCallback raw = mock(ToolCallback.class);
            when(raw.getToolDefinition()).thenReturn(
                    ToolDefinition.builder().name("mcp__filesystem__search")
                            .description("search").inputSchema("{}").build());
            when(f.governor.governOrRefuse("mcp__filesystem__search", raw, 7L, 99L))
                    .thenReturn(f.wrapped);

            try (MockedStatic<SyncMcpToolCallbackProvider> mocked =
                         mockStatic(SyncMcpToolCallbackProvider.class)) {
                SyncMcpToolCallbackProvider.Builder builder =
                        mock(SyncMcpToolCallbackProvider.Builder.class);
                SyncMcpToolCallbackProvider provider = mock(SyncMcpToolCallbackProvider.class);
                when(SyncMcpToolCallbackProvider.builder()).thenReturn(builder);
                when(builder.mcpClients(any(McpSyncClient.class))).thenReturn(builder);
                when(builder.build()).thenReturn(provider);
                when(provider.getToolCallbacks()).thenReturn(new ToolCallback[]{raw});

                List<ToolCallback> callbacks = callbacks(service, 7L, 99L);

                assertEquals(List.of(f.wrapped), callbacks,
                        "the role branch must append the governed callback, never the raw one");
                verify(f.governor).governOrRefuse("mcp__filesystem__search", raw, 7L, 99L);
            }
        }
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Prompt buildPrompt(AiChatMessageServiceImpl service, Long userId, Long conversationId)
            throws Exception {
        Method build = AiChatMessageServiceImpl.class.getDeclaredMethod("buildPrompt",
                cn.iocoder.yudao.module.ai.dal.dataobject.chat.AiChatConversationDO.class, Long.class,
                List.class, List.class,
                cn.iocoder.yudao.module.ai.framework.ai.core.webserch.AiWebSearchResponse.class,
                AiModelDO.class, AiChatMessageSendReqVO.class);
        build.setAccessible(true);

        cn.iocoder.yudao.module.ai.dal.dataobject.chat.AiChatConversationDO conversation =
                new cn.iocoder.yudao.module.ai.dal.dataobject.chat.AiChatConversationDO();
        conversation.setId(conversationId);
        conversation.setRoleId(1L);
        conversation.setTemperature(0.7);
        conversation.setMaxTokens(1024);

        AiModelDO model = new AiModelDO();
        model.setPlatform("OpenAI");
        model.setModel("gpt-4o");

        AiChatMessageSendReqVO request = new AiChatMessageSendReqVO();
        request.setContent("hello");
        request.setUseContext(Boolean.FALSE);

        // `buildCommonToolContext` copies the login user and tenant into the model options, and the
        // OpenAI options builder rejects null values; a real request always has both.
        //
        // `buildCommonToolContext` 会把登录用户与租户拷进模型选项，而 OpenAI 的 options builder 拒绝 null 值；
        // 真实请求里两者总是存在。
        LoginUser loginUser = new LoginUser();
        loginUser.setId(userId);
        loginUser.setTenantId(1L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
        TenantContextHolder.setTenantId(1L);
        try {
            return (Prompt) build.invoke(service, conversation, userId, List.of(), List.of(), null, model,
                    request);
        } finally {
            SecurityContextHolder.clearContext();
            TenantContextHolder.clear();
        }
    }

    @SuppressWarnings("unchecked")
    private static List<ToolCallback> callbacks(AiChatMessageServiceImpl service, Long userId, Long conversationId)
            throws Exception {
        Method get = AiChatMessageServiceImpl.class.getDeclaredMethod("getToolCallbackListByRoleId",
                Long.class, Long.class, Long.class);
        get.setAccessible(true);
        return (List<ToolCallback>) get.invoke(service, 1L, userId, conversationId);
    }

    private static AnnotationConfigApplicationContext refresh(Fixtures f, boolean withGovernor) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getBeanFactory().registerSingleton("chatMessageMapper", f.chatMessageMapper);
        context.getBeanFactory().registerSingleton("chatConversationService", f.chatConversationService);
        context.getBeanFactory().registerSingleton("chatRoleService", f.chatRoleService);
        context.getBeanFactory().registerSingleton("modelService", f.modelService);
        context.getBeanFactory().registerSingleton("knowledgeSegmentService", f.knowledgeSegmentService);
        context.getBeanFactory().registerSingleton("knowledgeDocumentService", f.knowledgeDocumentService);
        context.getBeanFactory().registerSingleton("toolService", f.toolService);
        context.getBeanFactory().registerSingleton("yudaoToolCallbackResolver", f.resolver);
        if (withGovernor) {
            context.getBeanFactory().registerSingleton("chatToolGovernor", f.governor);
        }
        context.register(AiChatMessageServiceImpl.class);
        context.refresh();
        return context;
    }

    private static final class Fixtures {

        private final AiChatMessageMapper chatMessageMapper = mock(AiChatMessageMapper.class);
        private final AiChatConversationService chatConversationService = mock(AiChatConversationService.class);
        private final AiChatRoleService chatRoleService = mock(AiChatRoleService.class);
        private final AiModelService modelService = mock(AiModelService.class);
        private final AiKnowledgeSegmentService knowledgeSegmentService = mock(AiKnowledgeSegmentService.class);
        private final AiKnowledgeDocumentService knowledgeDocumentService = mock(AiKnowledgeDocumentService.class);
        private final AiToolService toolService = mock(AiToolService.class);
        private final YudaoToolCallbackResolver resolver = mock(YudaoToolCallbackResolver.class);
        private final ChatToolGovernor governor = mock(ChatToolGovernor.class);
        private final ToolCallback delegate = mock(ToolCallback.class);
        private ToolCallback wrapped = mock(ToolCallback.class);

        private Fixtures() {
            AiChatRoleDO role = new AiChatRoleDO();
            role.setToolIds(List.of(10L));
            when(chatRoleService.getChatRole(1L)).thenReturn(role);

            AiToolDO tool = new AiToolDO();
            tool.setName("ps_get_all_persons");
            when(toolService.getToolList(List.of(10L))).thenReturn(List.of(tool));
            when(resolver.resolve("ps_get_all_persons")).thenReturn(delegate);
            when(governor.governOrRefuse("ps_get_all_persons", delegate, 7L, 99L)).thenReturn(wrapped);
        }
    }
}
