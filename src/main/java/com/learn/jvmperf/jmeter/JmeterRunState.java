package com.learn.jvmperf.jmeter;

public record JmeterRunState(
        JmeterRunStatus status,
        String startedAt,
        String finishedAt,
        int exitCode,
        String message,
        String log,
        boolean reportReady
) {

    public static JmeterRunState idle() {
        return new JmeterRunState(
                JmeterRunStatus.IDLE,
                null,
                null,
                -1,
                "Ready to run load test",
                "",
                false
        );
    }
}
