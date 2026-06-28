package com.learn.jvmperf.web;

public record HttpBinDelayResponse(
        int requestedDelaySeconds,
        long elapsedMs,
        String threadName,
        boolean virtualThread
) {
}
