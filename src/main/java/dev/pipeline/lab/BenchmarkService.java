package dev.pipeline.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BenchmarkService {
    private final BenchmarkRunRepository repository;
    private final AtomicBoolean running = new AtomicBoolean();

    public BenchmarkService(BenchmarkRunRepository repository) {
        this.repository = repository;
    }

    public BenchmarkRun run(BenchmarkRequest request) {
        if (!running.compareAndSet(false, true)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A benchmark is already running");
        }
        try {
            return repository.save(measure(request));
        } finally {
            running.set(false);
        }
    }

    public List<BenchmarkRun> recent() {
        return repository.findTop20ByOrderByIdDesc();
    }

    private BenchmarkRun measure(BenchmarkRequest request) {
        List<String> input = new ArrayList<>(request.records());
        for (int i = 0; i < request.records(); i++) {
            input.add((i % 32) + "," + (i % 1000));
        }

        long start = System.nanoTime();
        int[] groups = new int[request.records()];
        long[] values = new long[request.records()];
        for (int i = 0; i < input.size(); i++) {
            String line = input.get(i);
            int separator = line.indexOf(',');
            groups[i] = Integer.parseInt(line.substring(0, separator));
            values[i] = Long.parseLong(line.substring(separator + 1));
        }
        long parsed = System.nanoTime();

        for (int i = 0; i < values.length; i++) {
            long value = values[i] * 31 + groups[i];
            if (request.workload() == BenchmarkRequest.Workload.CPU_INTENSIVE) {
                for (int round = 0; round < request.complexity(); round++) {
                    value = Long.rotateLeft(value ^ 0x9E3779B97F4A7C15L, 13) * 31;
                }
            }
            values[i] = value;
        }
        long transformed = System.nanoTime();

        long[] totals = new long[32];
        for (int i = 0; i < values.length; i++) {
            totals[groups[i]] += values[i];
        }
        long checksum = 0;
        for (long total : totals) checksum ^= total;
        long finished = System.nanoTime();

        return new BenchmarkRun(request, finished - start, parsed - start,
                transformed - parsed, finished - transformed, checksum);
    }
}
