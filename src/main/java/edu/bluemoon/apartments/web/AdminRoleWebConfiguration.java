package edu.bluemoon.apartments.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AdminRoleWebConfiguration implements WebMvcConfigurer {
    private final AdminRoleAccessInterceptor adminRoleAccessInterceptor;

    public AdminRoleWebConfiguration(
            AdminRoleAccessInterceptor adminRoleAccessInterceptor) {
        this.adminRoleAccessInterceptor = adminRoleAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminRoleAccessInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/login");
    }
}