// Backend source file for Knife4jConfig.
package org.example.bookmanage.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class Knife4jConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        
        
        
        String metaRes = "classpath:/META-INF/resources/";
        
        
        registry.addResourceHandler("/api/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/")
                .resourceChain(false);
        registry.addResourceHandler("/api/swagger-ui/**")
                .addResourceLocations(metaRes)
                .resourceChain(false);
        registry.addResourceHandler("/api/*")
                .addResourceLocations(metaRes)
                .resourceChain(false);
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(getApiInfo());
    }

    private Info getApiInfo() {
        return new Info()
                .title("图书管理 API")
                .description("图书管理系统后端接口文档（Knife4j / OpenAPI 3）")
                .contact(new Contact().name("Example Project").email("contact@example.com"))
                .version("1.0");
    }
}
