# Pipeline Performance Lab

A small, full-stack performance engineering playground built with Java 17, Spring Boot, Spring Data JPA and H2. Configure a synthetic data pipeline, measure its stages, and compare persisted experiments in a browser dashboard.

## Run locally

Prerequisites: JDK 17+ and Maven 3.6.3+.

```shell
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Choose a record count and workload, then run an experiment. Select a row in **Recent experiments** to revisit it. Results are saved in the local `data/` directory and survive application restarts.

To run tests or package the application:

```shell
mvn test
mvn package
java -jar target/performance-lab-1.0.0.jar
```

Alternatively, with Docker:

```shell
docker build -t pipeline-performance-lab .
docker run --rm -p 8080:8080 -v pipeline-lab-data:/app/data pipeline-performance-lab
```

The named volume keeps H2 data between containers. GitHub Actions runs the Maven verification build on pushes and pull requests.

## How it works

The application generates deterministic comma-separated records, then measures three sequential, in-memory stages with `System.nanoTime()`:

1. **Parse** the generated strings into group and value arrays.
2. **Transform** the values. The CPU-intensive profile adds 1–100 rounds of arithmetic per record; complexity is ignored by the standard profile.
3. **Aggregate** values into 32 groups and compute a checksum.

End-to-end time covers those three stages, including array allocation and checksum calculation, but excludes input generation and database persistence. Throughput is the number of records divided by end-to-end time; stage shares use the measured stage durations. The bottleneck is the stage with the largest elapsed time, not an automatic diagnosis. A single benchmark can run per application instance; simultaneous requests receive HTTP 409. This limit does not coordinate across application instances.

This is an educational workload, **not JMH or a production profiler**. Results depend on JVM warm-up, garbage collection, machine load, and hardware; run multiple experiments under comparable conditions before drawing conclusions. The application measures batch duration, not per-record latency or percentiles.

## REST API

`POST /api/runs` executes a benchmark synchronously and returns `201 Created` with its measurements:

```json
{"records": 20000, "workload": "CPU_INTENSIVE", "complexity": 20}
```

`records` must be 100–100,000, `workload` must be `STANDARD` or `CPU_INTENSIVE`, and `complexity` must be 1–100. Invalid requests return HTTP 400. `GET /api/runs` returns up to 20 runs, newest first. Times are milliseconds and throughput is records per second.

The default H2 file URL can be overridden with `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`. Schema updates are automatic for this local demo; production deployments should use explicit migrations, authentication, rate limiting, and an appropriately configured database.
