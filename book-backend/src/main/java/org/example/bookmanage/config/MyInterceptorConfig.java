// Backend source file for MyInterceptorConfig.
package org.example.bookmanage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class MyInterceptorConfig implements WebMvcConfigurer {

    

    @Value("${file.base-path:}")
    private String configuredBasePath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String basePath = (configuredBasePath != null && !configuredBasePath.isBlank())
                ? (configuredBasePath.endsWith("/") ? configuredBasePath : configuredBasePath + "/")
                : System.getProperty("user.dir") + "/files/";
        Path projectRootPath = Path.of(basePath);
        String imgFolderPath = projectRootPath.resolve("img").toAbsolutePath().toString();
        registry.addResourceHandler("/api/img/**").addResourceLocations("file:" + imgFolderPath + "/");

        registry.addResourceHandler("doc.html")
                .addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("swagger-ui.html")
                .addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/");
    }
}
