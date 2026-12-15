// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Hangs the confirmation tool-presence guard on the runtime's decision routes.
 *
 * <p>Registered at low precedence so the audit-reader guard, which answers its own 403, registers
 * first; this guard only pre-empts a decision the caller may take.
 *
 * <p>把确认的工具在场守卫挂到运行时的裁决路由上。
 *
 * <p>以低优先级注册，让答自己 403 的审计读者守卫先注册；本守卫只提前接下调用方本就可作的裁决。
 */
@Configuration
@Order(Ordered.LOWEST_PRECEDENCE)
public class YudaoConfirmationToolPresenceWebConfig implements WebMvcConfigurer {

    private final YudaoConfirmationToolPresenceGuard guard;

    public YudaoConfirmationToolPresenceWebConfig(YudaoConfirmationToolPresenceGuard guard) {
        this.guard = guard;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(guard)
                .addPathPatterns("/ai/confirmations/**", "/ai/my/confirmations/**");
    }
}
