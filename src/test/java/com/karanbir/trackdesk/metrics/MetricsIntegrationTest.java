package com.karanbir.trackdesk.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

// @AutoConfigureObservability opts this test into the full observability stack,
// enabling PrometheusMeterRegistry so /actuator/prometheus is available.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureObservability
class MetricsIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void prometheusEndpoint_isReachable() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/actuator/prometheus", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void prometheusEndpoint_containsHttpRequestMetrics() {
        // Trigger a request first so the HTTP metric gets recorded
        restTemplate.getForEntity("http://localhost:" + port + "/api/tickets", String.class);

        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/actuator/prometheus", String.class);
        assertThat(response.getBody()).contains("http_server_requests_seconds");
    }

    @Test
    void customCounter_ticketsCreated_isRegistered() {
        Counter counter = meterRegistry.find("trackdesk.tickets.created").counter();
        assertThat(counter).isNotNull();
    }

    @Test
    void customCounter_ticketsResolved_isRegistered() {
        Counter counter = meterRegistry.find("trackdesk.tickets.resolved").counter();
        assertThat(counter).isNotNull();
    }

    @Test
    void customCounter_ticketsCreated_incrementsOnPost() {
        Counter counter = meterRegistry.find("trackdesk.tickets.created").counter();
        assertThat(counter).isNotNull();
        double before = counter.count();

        String body = """
                {
                  "title": "Metric test ticket",
                  "description": "Testing counter increment",
                  "status": "OPEN",
                  "priority": "MEDIUM",
                  "customerId": 1
                }
                """;

        ResponseEntity<String> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/tickets",
                new org.springframework.http.HttpEntity<>(body,
                        new org.springframework.http.HttpHeaders() {
                            {
                                setContentType(MediaType.APPLICATION_JSON);
                            }
                        }),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(counter.count()).isGreaterThan(before);
    }
}
