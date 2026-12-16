package com.grsu.grsu_graduation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 集中配置跨域、静态资源和会话拦截规则，避免把这些配置分散到各控制器。 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private static final String[] ALLOWED_METHODS = {"GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"};
    private static final String[] ALLOWED_SRCS = {"http://localhost:7070", "https://aesthetic-mousse-77d3c2.netlify.app"};

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/apis/store/**").allowedOrigins(ALLOWED_SRCS).allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/clips").allowedOrigins(ALLOWED_SRCS).allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/memories").allowedOrigins(ALLOWED_SRCS).allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/users").allowedOrigins(ALLOWED_SRCS).allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/auth/**").allowedOrigins(ALLOWED_SRCS).allowedMethods(ALLOWED_METHODS);
    }

    /** 将/resources映射到前端资源目录，使运行时上传的图片无需重新打包即可访问。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 上传目录已由下面的/resources/**统一映射，不再单独注册。
        registry.addResourceHandler("/resources/**")
            .addResourceLocations("file:../client/src/resources/");
    }

    /** 写请求要求有效会话；读请求、登录、登出和回忆墙保持公开。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
            .addPathPatterns("/apis/**")
            .excludePathPatterns("/apis/auth/login", "/apis/auth/logout", "/apis/memories");
    }
}