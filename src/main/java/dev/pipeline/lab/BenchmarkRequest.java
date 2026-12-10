package dev.pipeline.lab;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BenchmarkRequest(
        @Min(100) @Max(100000) int records,
        @NotNull Workload workload,
        @Min(1) @Max(100) int complexity) {
    public enum Workload {
        STANDARD, CPU_INTENSIVE
    }
}
