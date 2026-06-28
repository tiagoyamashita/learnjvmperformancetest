package com.learn.jvmperf.web;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HttpBinClient {

    private final RestClient restClient;

    public HttpBinClient(@Qualifier("httpBinRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public void delay(int seconds) {
        restClient.get()
                .uri("/delay/{seconds}", seconds)
                .retrieve()
                .toBodilessEntity();
    }
}
