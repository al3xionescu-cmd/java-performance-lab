package dev.pipeline.lab;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BenchmarkRunRepository extends JpaRepository<BenchmarkRun, Long> {
    List<BenchmarkRun> findTop20ByOrderByIdDesc();
}
