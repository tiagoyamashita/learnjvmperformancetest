package com.learn.jvmperf.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final Path htmlReportDir;

    public WebConfig(@Value("${app.jmeter.results-dir}") String resultsDir) {
        this.htmlReportDir = Path.of(System.getProperty("user.dir")).resolve(resultsDir).resolve("html-report");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/jmeter-report/**")
                .addResourceLocations(htmlReportDir.toUri().toString());
    }
}
