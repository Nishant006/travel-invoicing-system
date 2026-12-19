package com.travel.invoicing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class TravelInvoicingApplicationIT {

    @Autowired
    private JdbcClient jdbc;

    @LocalServerPort
    private int port;

    @Test
    void applicationStartsWithRealPostgresAndReportsDatabaseReadiness() throws Exception {
        assertThat(jdbc.sql("SELECT 1").query(Integer.class).single()).isEqualTo(1);

        assertStatusUp("/health/readiness");
    }

    @Test
    void healthAndLivenessEndpointsReportUp() throws Exception {
        assertStatusUp("/health");
        assertStatusUp("/health/liveness");
    }

    private void assertStatusUp(String path) throws Exception {
        try (HttpClient client =
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(JsonMapper.builder()
                            .build()
                            .readTree(response.body())
                            .get("status")
                            .asString())
                    .isEqualTo("UP");
        }
    }
}
