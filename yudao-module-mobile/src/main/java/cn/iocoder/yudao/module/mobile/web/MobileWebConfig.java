package cn.iocoder.yudao.module.mobile.web;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.web.config.WebProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registers the mobile body ceiling on the mobile BFF's path prefix.
 *
 * 把移动端正文上限挂到移动 BFF 的路径前缀上。
 */
@Configuration(proxyBeanMethods = false)
public class MobileWebConfig {

    @Bean
    public FilterRegistrationBean<MobileRequestBodyLimitFilter> mobileRequestBodyLimitFilter(
            WebProperties webProperties) {
        FilterRegistrationBean<MobileRequestBodyLimitFilter> registration =
                new FilterRegistrationBean<>(new MobileRequestBodyLimitFilter());
        registration.setName("mobileRequestBodyLimitFilter");
        registration.addUrlPatterns(webProperties.getAdminApi().getPrefix() + "/mobile/*");
        // Ahead of the servlet but inside the response filter below.
        // 排在 servlet 之前，但在下面的响应过滤器之内。
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<MobileResponseStatusFilter> mobileResponseStatusFilter(
            WebProperties webProperties) {
        FilterRegistrationBean<MobileResponseStatusFilter> registration =
                new FilterRegistrationBean<>(new MobileResponseStatusFilter());
        registration.setName("mobileResponseStatusFilter");
        registration.addUrlPatterns(webProperties.getAdminApi().getPrefix() + "/mobile/*");
        // Outside the body ceiling, so it wraps every response this prefix writes.
        // 包住正文上限过滤器，笼罩这个前缀写出的所有响应。
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

}
