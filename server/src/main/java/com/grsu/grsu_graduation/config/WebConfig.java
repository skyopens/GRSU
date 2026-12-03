package com.grsu.grsu_graduation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for the demo backend, configured in one place instead of annotating every controller.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private static final String[] ALLOWED_METHODS = {"GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"};

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/apis/store/**").allowedOrigins("*").allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/clips").allowedOrigins("*").allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/roles").allowedOrigins("*").allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/todos/**").allowedOrigins("*").allowedMethods(ALLOWED_METHODS);
        registry.addMapping("/apis/auth/**").allowedOrigins("*").allowedMethods(ALLOWED_METHODS);
    }

    /** Serve runtime uploads directly from their existing source directory. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // registry.addResourceHandler("/resources/pictures/store/uploads/**")
        //     .addResourceLocations("file:../client/src/resources/pictures/store/uploads/");
        registry.addResourceHandler("/resources/**")
            .addResourceLocations("file:../client/src/resources/");
    }

    /** Requires authentication for writes; reads, login, logout and the todo demo stay public. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
            .addPathPatterns("/apis/**")
            .excludePathPatterns("/apis/auth/login", "/apis/auth/logout", "/apis/todos/**");
    }
}
