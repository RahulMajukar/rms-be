package com.swajyot.log.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:5173")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true);
    }
    
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Existing images handler
        registry.addResourceHandler("/images/**")
                .addResourceLocations("file:C:/Users/newuser/Desktop/properlogmgmt/be/swajyot-logmgmt-be/src/main/resources/static/images/");
        
        // New signatures handler
        registry.addResourceHandler("/signatures/**")
                .addResourceLocations("file:" + System.getProperty("user.dir") + "/src/main/resources/static/signatures/");
        
        // General static resources
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");
    }
}