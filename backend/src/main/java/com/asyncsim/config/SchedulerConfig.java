package com.asyncsim.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class SchedulerConfig {
    @Bean(destroyMethod = "shutdown")
    ScheduledExecutorService scheduledExecutorService(@Value("${asyncsim.scheduler.pool-size:8}") int poolSize) {
        return Executors.newScheduledThreadPool(poolSize);
    }
}
