package cn.iocoder.yudao.module.ai.service.model;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.ai.controller.admin.model.vo.tool.AiToolSaveReqVO;
import cn.iocoder.yudao.module.ai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.ai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.ai.framework.ai.config.AiAutoConfiguration;
import cn.iocoder.yudao.module.ai.framework.ai.core.YudaoToolCallbackResolver;
import cn.iocoder.yudao.module.ai.tool.method.PersonServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static cn.iocoder.yudao.module.ai.enums.ErrorCodeConstants.TOOL_NAME_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The chat-private holder keeps the sample names valid for the admin tool row while MCP is on.
 * 开 MCP 时，聊天私有 holder 仍让示例名字能通过管理端工具行的校验。
 */
class YudaoToolCallbackFallbackTest {

    @Test
    void createToolAcceptsASampleNameWhileMcpIsOn() {
        try (AnnotationConfigApplicationContext context = refresh(true)) {
            AiToolSaveReqVO reqVO = new AiToolSaveReqVO();
            reqVO.setName("ps_get_all_persons");
            reqVO.setDescription("probe");
            reqVO.setStatus(0);

            assertEquals(42L, context.getBean(AiToolService.class).createTool(reqVO),
                    "the admin tool-name check must resolve a ps_* name through the holder");
        }
    }

    @Test
    void createToolStillRejectsAnUnknownNameWhileMcpIsOn() {
        try (AnnotationConfigApplicationContext context = refresh(true)) {
            AiToolSaveReqVO reqVO = new AiToolSaveReqVO();
            reqVO.setName("ps_missing_tool");
            reqVO.setDescription("probe");
            reqVO.setStatus(0);

            ServiceException failure = assertThrows(ServiceException.class,
                    () -> context.getBean(AiToolService.class).createTool(reqVO));
            assertEquals(TOOL_NAME_NOT_EXISTS.getCode(), failure.getCode());
        }
    }

    private static AnnotationConfigApplicationContext refresh(boolean mcpEnabled) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("fallback-test",
                Map.of("spring.ai.mcp.server.enabled", Boolean.toString(mcpEnabled))));
        context.register(AiAutoConfiguration.class, PersonServiceImpl.class,
                YudaoToolCallbackResolver.class, AiToolServiceImpl.class, FixtureConfig.class);
        context.refresh();
        return context;
    }

    @Configuration
    static class FixtureConfig {

        @Bean
        AiToolMapper toolMapper() {
            AiToolMapper mapper = mock(AiToolMapper.class);
            when(mapper.insert(any(AiToolDO.class))).thenAnswer(invocation -> {
                ((AiToolDO) invocation.getArgument(0)).setId(42L);
                return 1;
            });
            return mapper;
        }

        /**
         * Named like Spring AI's own resolver on purpose: this is the bean that used to capture the
         * service's {@code @Resource} field by name and fail the type check.
         *
         * 刻意与 Spring AI 自己的解析器同名：正是这个 bean 曾按名字抢中服务的 {@code @Resource} 字段，
         * 导致类型校验失败。
         */
        @Bean
        ToolCallbackResolver toolCallbackResolver() {
            return toolName -> null;
        }
    }
}
