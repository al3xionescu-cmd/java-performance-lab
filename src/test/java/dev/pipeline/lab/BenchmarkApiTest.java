package dev.pipeline.lab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:labtest;DB_CLOSE_DELAY=-1")
class BenchmarkApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired BenchmarkRunRepository repository;

    @BeforeEach
    void clearRuns() {
        repository.deleteAll();
    }

    @Test
    void createsMeasuredRunAndReturnsItInHistory() throws Exception {
        String result = mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"records\":1000,\"workload\":\"STANDARD\",\"complexity\":20}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.records").value(1000))
                .andExpect(jsonPath("$.workload").value("STANDARD"))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        JsonNode run = mapper.readTree(result);
        assertThat(run.path("elapsedMs").asDouble()).isPositive();
        assertThat(run.path("throughput").asDouble()).isPositive();
        assertThat(run.path("parseMs").asDouble() + run.path("transformMs").asDouble()
                + run.path("aggregateMs").asDouble()).isCloseTo(run.path("elapsedMs").asDouble(),
                        org.assertj.core.data.Offset.offset(0.000001));
        assertThat(run.path("bottleneck").asText()).isIn("PARSE", "TRANSFORM", "AGGREGATE");
        mvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(run.path("id").asLong()));
    }

    @Test
    void rejectsInvalidInputsWithoutPersistingRuns() throws Exception {
        for (String body : new String[] {
                "{\"records\":99,\"workload\":\"STANDARD\",\"complexity\":1}",
                "{\"records\":100001,\"workload\":\"STANDARD\",\"complexity\":1}",
                "{\"records\":100,\"workload\":\"STANDARD\",\"complexity\":0}",
                "{\"records\":100,\"workload\":\"STANDARD\",\"complexity\":101}",
                "{\"records\":100,\"complexity\":1}",
                "{\"records\":100,\"workload\":\"UNKNOWN\",\"complexity\":1}"
        }) {
            mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(repository.count()).isZero();
    }

    @Test
    void cpuWorkloadProducesDeterministicChecksumAndRespondsToComplexity() throws Exception {
        long first = checksum(5);
        assertThat(checksum(5)).isEqualTo(first);
        assertThat(checksum(6)).isNotEqualTo(first);
    }

    @Test
    void historyReturnsOnlyTwentyMostRecentRuns() throws Exception {
        for (int i = 0; i < 21; i++) {
            mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"records\":100,\"workload\":\"STANDARD\",\"complexity\":1}"))
                    .andExpect(status().isCreated());
        }
        String history = mvc.perform(get("/api/runs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode items = mapper.readTree(history);
        assertThat(items.size()).isEqualTo(20);
        assertThat(items.get(0).path("id").asLong()).isGreaterThan(items.get(19).path("id").asLong());
    }

    private long checksum(int complexity) throws Exception {
        String result = mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"records\":1000,\"workload\":\"CPU_INTENSIVE\",\"complexity\":" + complexity + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(result).path("checksum").asLong();
    }
}
