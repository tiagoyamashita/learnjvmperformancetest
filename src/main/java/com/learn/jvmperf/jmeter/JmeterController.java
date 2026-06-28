package com.learn.jvmperf.jmeter;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jmeter")
public class JmeterController {

    private final JmeterRunner jmeterRunner;

    public JmeterController(JmeterRunner jmeterRunner) {
        this.jmeterRunner = jmeterRunner;
    }

    @PostMapping("/run")
    public JmeterRunState run() {
        return jmeterRunner.startRun();
    }

    @GetMapping("/status")
    public JmeterRunState status() {
        return jmeterRunner.getState();
    }
}
