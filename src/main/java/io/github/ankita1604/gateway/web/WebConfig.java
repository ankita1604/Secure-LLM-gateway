package io.github.ankita1604.gateway.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import io.github.ankita1604.gateway.access.AccessInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AccessInterceptor accessInterceptor;

    public WebConfig(AccessInterceptor accessInterceptor) {
        this.accessInterceptor = accessInterceptor;
    }

    /**
     * Covers every path, so a new endpoint is protected without anyone remembering to add it.
     * The health check is served by Actuator, outside these interceptors, and stays open.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(accessInterceptor).excludePathPatterns("/error");
    }
}
