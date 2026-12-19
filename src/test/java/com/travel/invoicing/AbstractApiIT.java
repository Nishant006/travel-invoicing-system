package com.travel.invoicing;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
public abstract class AbstractApiIT {

    @LocalServerPort
    protected int port;

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected JsonMapper mapper;

    protected RestTestClient client;

    protected static JsonNode json(RestTestClient.ResponseSpec response, JsonMapper mapper) {
        String body = response.returnResult(String.class).getResponseBody();
        return mapper.readTree(body);
    }

    @BeforeEach
    void resetDatabaseAndClient() {
        jdbc.sql("TRUNCATE invoices, transactions CASCADE").update();
        client = RestTestClient.bindToServer().baseUrl(baseUrl()).build();
    }

    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    protected ObjectNode seed(String key) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/task-b/seed-payloads.json")) {
            assertThat(stream).isNotNull();
            return (ObjectNode) mapper.readTree(stream).get(key).deepCopy();
        }
    }

    protected RestTestClient.ResponseSpec postJson(String path, Object body) {
        return client.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body instanceof String text ? text : mapper.writeValueAsString(body))
                .exchange();
    }

    protected RestTestClient.ResponseSpec get(String path) {
        return client.get().uri(path).accept(MediaType.APPLICATION_JSON).exchange();
    }

    protected JsonNode body(RestTestClient.ResponseSpec response) {
        return json(response, mapper);
    }

    protected long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
