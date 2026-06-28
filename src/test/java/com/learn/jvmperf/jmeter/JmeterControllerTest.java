package com.learn.jvmperf.jmeter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JmeterController.class)
class JmeterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JmeterRunner jmeterRunner;

    @Test
    void statusReturnsIdle() throws Exception {
        when(jmeterRunner.getState()).thenReturn(JmeterRunState.idle());

        mockMvc.perform(get("/api/jmeter/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IDLE"));
    }

    @Test
    void runStartsTest() throws Exception {
        when(jmeterRunner.startRun()).thenReturn(new JmeterRunState(
                JmeterRunStatus.RUNNING,
                "20:00:00",
                null,
                -1,
                "JMeter is running…",
                "",
                false
        ));

        mockMvc.perform(post("/api/jmeter/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNNING"));
    }
}
