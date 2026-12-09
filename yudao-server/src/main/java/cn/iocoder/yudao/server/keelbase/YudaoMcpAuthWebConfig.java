// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.security.CallerAuthenticator;
import cn.iocoder.yudao.framework.common.biz.system.permission.PermissionCommonApi;
import cn.iocoder.yudao.framework.security.config.SecurityProperties;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * <p>Registers {@link YudaoMcpAuthGate} on the endpoints the MCP server actually mounts.
 *
 * <p>The paths are read from Spring AI 2.0.1's own keys, so the gate cannot drift from the routes.
 * Note that the AI module's {@code aiSecurityConfiguration} still reads the older
 * {@code spring.ai.mcp.server.streamable-http-endpoint} key, which 2.0.1 no longer binds; that
 * configuration is left as found, and this registration accepts both spellings — the 2.0.1 key
 * first, then the older one, then the framework default {@code /mcp}.
 *
 * <p>The condition mirrors the framework: Spring AI's {@code McpServerProperties.enabled} defaults to
 * <b>true</b>, so a deployment that deletes the key still mounts the server. {@code matchIfMissing}
 * is therefore true as well: the gate must be present whenever the server can be. This line's own
 * {@code application.yaml} pins {@code enabled: false}, so the default-off state registers nothing.
 *
 * <p>Order: ahead of Spring Security's chain ({@code -100}) so the refusal is a real HTTP 401 written
 * by this gate rather than the framework's {@code 200 + {code:401}} body.
 *
 * 把 {@link YudaoMcpAuthGate} 挂到 MCP 服务端**实际**挂载的那些端点上。
 *
 * <p>路径取自 Spring AI 2.0.1 自己的键，故闸与路由不会各说各话。注意 AI 模块的
 * {@code aiSecurityConfiguration} 仍在读旧的 {@code spring.ai.mcp.server.streamable-http-endpoint}，
 * 而 2.0.1 已不再绑定该键；那处配置保持原样，本注册两种写法都认——先 2.0.1 的键，再旧键，最后框架默认
 * {@code /mcp}。
 *
 * <p>条件与框架同口径：Spring AI 的 {@code McpServerProperties.enabled} 默认是**真**，故一个删掉该键的
 * 部署仍会挂载服务端；{@code matchIfMissing} 因此也为真——服务端可能在时，闸就得在。本线的
 * {@code application.yaml} 明确写死 {@code enabled: false}，所以默认关的状态下什么都不注册。
 *
 * <p>顺序：排在 Spring Security 链（{@code -100}）之前，使拒绝是本闸写出的**真 HTTP 401**，而不是框架的
 * {@code 200 + {code:401}} 正文。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "spring.ai.mcp.server.enabled", havingValue = "true", matchIfMissing = true)
public class YudaoMcpAuthWebConfig {

    @Bean
    public FilterRegistrationBean<YudaoMcpAuthGate> yudaoMcpAuthGate(
            CallerAuthenticator callerAuthenticator,
            PermissionCommonApi permissionCommonApi,
            SecurityProperties securityProperties,
            @Value("${spring.ai.mcp.server.sse-endpoint:/sse}") String sseEndpoint,
            @Value("${spring.ai.mcp.server.sse-message-endpoint:/mcp/message}") String sseMessageEndpoint,
            @Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:}") String streamableEndpoint,
            @Value("${spring.ai.mcp.server.streamable-http-endpoint:/mcp}") String legacyStreamableEndpoint) {
        Set<String> paths = new LinkedHashSet<>();
        Set<String> bodyPaths = new LinkedHashSet<>();
        addIfPresent(paths, sseEndpoint);
        addIfPresent(paths, sseMessageEndpoint);
        addIfPresent(bodyPaths, sseMessageEndpoint);
        // 2.0.1 binds `streamable-http.mcp-endpoint`; the older key is still read by the AI module's
        // security configuration, so accept it when the current key is absent.
        // 2.0.1 绑定 `streamable-http.mcp-endpoint`；旧键仍被 AI 模块的安全配置读取，故新键缺席时改认旧键。
        String streamable = streamableEndpoint.isBlank() ? legacyStreamableEndpoint : streamableEndpoint;
        addIfPresent(paths, streamable);
        addIfPresent(bodyPaths, streamable);

        FilterRegistrationBean<YudaoMcpAuthGate> registration = new FilterRegistrationBean<>(
                new YudaoMcpAuthGate(true, securityProperties.getTokenHeader(), paths, bodyPaths,
                        callerAuthenticator, permissionCommonApi));
        registration.setName("yudaoMcpAuthGate");
        registration.addUrlPatterns(paths.toArray(new String[0]));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    /**
     * Normalises one configured endpoint and registers both its exact form and its trailing-slash
     * form, so a request to {@code /mcp/} still reaches the gate instead of slipping past the servlet
     * mapping. / 归一一个配置端点，并同时登记其精确形式与带尾斜杠的形式，使 {@code /mcp/} 仍能进闸，
     * 而不是从 servlet 映射旁滑过去。
     */
    private static void addIfPresent(Set<String> paths, String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        String normalized = path.length() > 1 && path.endsWith("/")
                ? path.substring(0, path.length() - 1)
                : path;
        paths.add(normalized);
        if (!normalized.endsWith("/")) {
            paths.add(normalized + "/");
        }
    }
}
