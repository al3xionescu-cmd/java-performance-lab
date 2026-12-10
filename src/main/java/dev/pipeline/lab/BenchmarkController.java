package dev.pipeline.lab;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/runs")
public class BenchmarkController {
    private final BenchmarkService service;

    public BenchmarkController(BenchmarkService service) {
        this.service = service;
    }

    @GetMapping
    public List<BenchmarkRun> recent() {
        return service.recent();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BenchmarkRun run(@Valid @RequestBody BenchmarkRequest request) {
        return service.run(request);
    }
}
