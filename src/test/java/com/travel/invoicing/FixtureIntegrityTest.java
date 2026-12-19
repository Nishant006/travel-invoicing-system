package com.travel.invoicing;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FixtureIntegrityTest {

    private static final List<String> TRIP_KEYS = List.of("flight", "hotel", "rail", "trip_fee", "agent_call_fee");

    private static JsonNode fixture(String name) throws IOException {
        try (InputStream stream = FixtureIntegrityTest.class.getResourceAsStream("/fixtures/task-b/" + name)) {
            assertThat(stream).as("Packaged assignment fixture %s", name).isNotNull();
            return JsonMapper.builder().build().readTree(stream);
        }
    }

    @Test
    void tripFixturesMatchTheExpectedGrossTotalWithoutAddingTaxesOrFeesAgain() throws IOException {
        JsonNode seeds = fixture("seed-payloads.json");
        JsonNode expected = fixture("expected-invoice.json");
        BigDecimal total = BigDecimal.ZERO;

        for (String key : TRIP_KEYS) {
            BigDecimal amount = new BigDecimal(seeds.get(key).get("total").asString());
            assertThat(amount)
                    .isEqualByComparingTo(expected.get("totals").get(key).asString());
            total = total.add(amount);
        }

        assertThat(total).isEqualByComparingTo("685.70");
        assertThat(total)
                .isEqualByComparingTo(expected.get("totals").get("grand_total").asString());
    }

    @Test
    void suppliedSeedsContainEveryRequiredMetadataFamily() throws IOException {
        JsonNode seeds = fixture("seed-payloads.json");

        assertThat(seeds.get("flight").get("metadata").get("coupons").size()).isEqualTo(1);
        assertThat(seeds.get("flight")
                        .get("metadata")
                        .get("coupons")
                        .get(0)
                        .get("flight_number")
                        .asString())
                .isEqualTo("BA982");
        assertThat(seeds.get("hotel")
                        .get("metadata")
                        .get("address")
                        .get("street")
                        .asString())
                .isEqualTo("12 Kingsway");
        assertThat(seeds.get("rail").get("metadata").get("legs").size()).isEqualTo(2);
        assertThat(seeds.get("trip_fee").get("metadata").get("fee_kind").asString())
                .isEqualTo("trip_fee");
        assertThat(seeds.get("agent_call_fee").get("metadata").get("fee_kind").asString())
                .isEqualTo("agent_call_fee");
        assertThat(seeds.get("duplicate_flight").get("external_id").asString())
                .isEqualTo(seeds.get("flight").get("external_id").asString());
    }
}
