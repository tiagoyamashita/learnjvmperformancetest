package com.learn.jvmperf.jmeter;

public interface JmeterRunner {

    JmeterRunState getState();

    JmeterRunState startRun();
}
