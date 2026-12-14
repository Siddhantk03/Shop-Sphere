package com.ECommerce.App.modules.admin;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.util.Collection;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.health.actuate.endpoint.HealthDescriptor;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only metrics, protected by the existing /api/admin/** authorization rule. */
@RestController
public class SystemHealthController {
    private final HealthEndpoint healthEndpoint;
    private final MeterRegistry metrics;

    public SystemHealthController(HealthEndpoint healthEndpoint, MeterRegistry metrics) {
        this.healthEndpoint = healthEndpoint;
        this.metrics = metrics;
    }

    @GetMapping("/api/admin/system-health")
    public ResponseEntity<Snapshot> snapshot() {
        String status = healthEndpoint.health().getStatus().getCode();
        HealthDescriptor db = healthEndpoint.healthForPath("db");
        String database = db == null ? "UNKNOWN" : db.getStatus().getCode();

        var heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        var os = ManagementFactory.getOperatingSystemMXBean();
        Double cpuPercent = null;
        if (os instanceof com.sun.management.OperatingSystemMXBean extended) {
            double load = extended.getProcessCpuLoad();
            if (Double.isFinite(load) && load >= 0) cpuPercent = load * 100;
        }

        Collection<Timer> timers = metrics.find("http.server.requests").timers();
        long requests = 0;
        long errors = 0;
        double totalMillis = 0;
        for (Timer timer : timers) {
            long count = timer.count();
            requests += count;
            totalMillis += timer.totalTime(TimeUnit.MILLISECONDS);
            String code = timer.getId().getTag("status");
            if (code != null && code.matches("5[0-9]{2}")) errors += count;
        }
        Double meanMillis = requests == 0 ? null : totalMillis / requests;
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Snapshot(
                status, database, Instant.now(),
                ManagementFactory.getRuntimeMXBean().getUptime() / 1000,
                heap.getUsed(), heap.getMax(), cpuPercent,
                ManagementFactory.getThreadMXBean().getThreadCount(),
                requests, errors, meanMillis));
    }

    public record Snapshot(String status, String database, Instant checkedAt, long uptimeSeconds,
                           long heapUsedBytes, long heapMaxBytes, Double processCpuPercent,
                           int liveThreads, long requests, long serverErrors, Double meanResponseMillis) {}
}
