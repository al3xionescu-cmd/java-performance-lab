package dev.pipeline.lab;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "benchmark_runs")
public class BenchmarkRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant createdAt;
    private int records;
    @Enumerated(EnumType.STRING)
    private BenchmarkRequest.Workload workload;
    private int complexity;
    private double elapsedMs;
    private double parseMs;
    private double transformMs;
    private double aggregateMs;
    private double throughput;
    private long checksum;

    protected BenchmarkRun() {
    }

    BenchmarkRun(BenchmarkRequest request, long elapsedNanos, long parseNanos,
                 long transformNanos, long aggregateNanos, long checksum) {
        this.createdAt = Instant.now();
        this.records = request.records();
        this.workload = request.workload();
        this.complexity = request.complexity();
        this.elapsedMs = elapsedNanos / 1_000_000.0;
        this.parseMs = parseNanos / 1_000_000.0;
        this.transformMs = transformNanos / 1_000_000.0;
        this.aggregateMs = aggregateNanos / 1_000_000.0;
        this.throughput = request.records() * 1_000_000_000.0 / elapsedNanos;
        this.checksum = checksum;
    }

    public Long getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public int getRecords() { return records; }
    public BenchmarkRequest.Workload getWorkload() { return workload; }
    public int getComplexity() { return complexity; }
    public double getElapsedMs() { return elapsedMs; }
    public double getParseMs() { return parseMs; }
    public double getTransformMs() { return transformMs; }
    public double getAggregateMs() { return aggregateMs; }
    public double getThroughput() { return throughput; }
    public long getChecksum() { return checksum; }

    public String getBottleneck() {
        if (parseMs >= transformMs && parseMs >= aggregateMs) return "PARSE";
        if (transformMs >= aggregateMs) return "TRANSFORM";
        return "AGGREGATE";
    }
}
