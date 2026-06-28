package com.learn.jvmperf.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final HttpBinClient httpBinClient;

    public DemoController(HttpBinClient httpBinClient) {
        this.httpBinClient = httpBinClient;
    }

    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of("message", "Hello from Spring Boot!");
    }

    /**
     * Simulates a blocking I/O call (e.g. database or HTTP client).
     * With virtual threads, many concurrent sleeps are cheap because
     * the carrier platform thread is released while waiting.
     */
    @GetMapping("/sleep")
    public SleepResponse sleep(@RequestParam(defaultValue = "100") long ms) throws InterruptedException {
        long startNanos = System.nanoTime();
        Thread.sleep(ms);
        Thread current = Thread.currentThread();
        return new SleepResponse(
                ms,
                (System.nanoTime() - startNanos) / 1_000_000,
                current.getName(),
                current.isVirtual()
        );
    }

    /**
     * Calls an external HTTP service (httpbin.org) that delays before responding.
     * Unlike {@link #sleep(long)}, this performs real network I/O while blocked.
     */
    @GetMapping("/httpbin-delay")
    public HttpBinDelayResponse httpBinDelay(@RequestParam(defaultValue = "1") int seconds) {
        long startNanos = System.nanoTime();
        httpBinClient.delay(seconds);
        Thread current = Thread.currentThread();
        return new HttpBinDelayResponse(
                seconds,
                (System.nanoTime() - startNanos) / 1_000_000,
                current.getName(),
                current.isVirtual()
        );
    }

    @GetMapping("/thread-info")
    public ThreadInfoResponse threadInfo() {
        Thread current = Thread.currentThread();
        return new ThreadInfoResponse(
                current.getName(),
                current.isVirtual(),
                Thread.currentThread().getClass().getName()
        );
    }
}
