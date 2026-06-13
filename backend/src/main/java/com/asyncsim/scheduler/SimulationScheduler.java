package com.asyncsim.scheduler;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Component
public class SimulationScheduler {
    private final ScheduledExecutorService executorService;
    private final Map<UUID, List<ScheduledFuture<?>>> futuresByRun = new ConcurrentHashMap<>();

    public SimulationScheduler(ScheduledExecutorService executorService) {
        this.executorService = executorService;
    }

    public void schedule(UUID runId, Runnable task, int delaySeconds) {
        ScheduledFuture<?> future = executorService.schedule(task, delaySeconds, TimeUnit.SECONDS);
        futuresByRun.computeIfAbsent(runId, ignored -> new ArrayList<>()).add(future);
    }

    public boolean cancel(UUID runId) {
        List<ScheduledFuture<?>> futures = futuresByRun.remove(runId);
        if (futures == null) {
            return false;
        }
        boolean cancelled = false;
        for (ScheduledFuture<?> future : futures) {
            cancelled = future.cancel(false) || cancelled;
        }
        return cancelled;
    }

    public void clear(UUID runId) {
        futuresByRun.remove(runId);
    }
}
