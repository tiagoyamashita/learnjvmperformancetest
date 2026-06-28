package com.learn.jvmperf.web;

public record ThreadInfoResponse(
        String threadName,
        boolean virtualThread,
        String threadClass
) {
}
