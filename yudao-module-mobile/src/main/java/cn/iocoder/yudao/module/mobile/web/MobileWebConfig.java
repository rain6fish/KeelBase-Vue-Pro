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
        // Ahead of the servlet but after Spring Security, which runs at -100.
        // 排在 servlet 之前、Spring Security（-100）之后。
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
        // Outside the body ceiling so it wraps whatever the MVC layer writes.
        // 包住正文上限过滤器，以便笼罩 MVC 层写出的任何响应。
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 30);
        return registration;
    }

}
