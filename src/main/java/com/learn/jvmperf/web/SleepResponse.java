package com.learn.jvmperf.web;

public record SleepResponse(
        long requestedSleepMs,
        long elapsedMs,
        String threadName,
        boolean virtualThread
) {
}
