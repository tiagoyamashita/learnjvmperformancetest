package com.learn.jvmperf.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
@AutoConfigureMockRestServiceServer
class HttpBinClientTest {

    @Autowired
    private MockRestServiceServer mockServer;

    @Autowired
    private HttpBinClient httpBinClient;

    @Test
    void delayCallsHttpBin() {
        mockServer.expect(requestTo("https://httpbin.org/delay/2"))
                .andRespond(withSuccess());

        httpBinClient.delay(2);

        mockServer.verify();
    }
}
