package com.learn.jvmperf.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Bean
    RestClient httpBinRestClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.httpbin.base-url}") String baseUrl) {
        return restClientBuilder.baseUrl(baseUrl).build();
    }
}
