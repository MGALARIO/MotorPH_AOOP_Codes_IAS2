package com.motorph.payroll.service;

/**
 * Read-only access to JVM runtime metrics for the admin/system-monitor views.
 * Keeps {@code Runtime.getRuntime()} usage out of the UI layer so dashboard
 * code only depends on services.
 */
public final class SystemMonitorService {

    private SystemMonitorService() {}

    /**
     * Returns {@code [usedMb, maxMb]} for the current heap.
     */
    public static long[] getHeapUsageMb() {
        Runtime rt = Runtime.getRuntime();
        return new long[]{
            (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024),
            rt.maxMemory() / (1024 * 1024)
        };
    }

    /** Number of processors available to the JVM. */
    public static int getAvailableProcessors() {
        return Runtime.getRuntime().availableProcessors();
    }
}
