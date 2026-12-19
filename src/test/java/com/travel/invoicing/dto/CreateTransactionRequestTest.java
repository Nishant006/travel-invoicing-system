package com.travel.invoicing.dto;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.request.metadata.FlightMetadata;
import com.travel.invoicing.dto.request.metadata.HotelMetadata;
import com.travel.invoicing.dto.request.metadata.NavanFeeMetadata;
import com.travel.invoicing.dto.request.metadata.RailMetadata;
import com.travel.invoicing.dto.request.metadata.TransactionMetadata;
import com.travel.invoicing.model.FeeKind;
import com.travel.invoicing.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.exc.InvalidTypeIdException;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateTransactionRequestTest extends AbstractJsonBindingTest {

    private static ObjectNode first(ArrayNode array) {
        return (ObjectNode) array.get(0);
    }

    @ParameterizedTest
    @CsvSource({
        "flight, FLIGHT",
        "hotel, HOTEL",
        "rail, RAIL",
        "trip_fee, NAVAN_FEE",
        "agent_call_fee, NAVAN_FEE",
        "duplicate_flight, FLIGHT"
    })
    void everySuppliedSeedBindsToItsTypedMetadataAndIsValid(String seed, TransactionType type) throws IOException {
        CreateTransactionRequest request = bind(seed(seed), CreateTransactionRequest.class);

        assertThat(request.type()).isEqualTo(type);
        assertThat(request.metadata()).isInstanceOf(TransactionMetadata.typeFor(type));
        assertThat(violations(request)).isEmpty();
    }

    @Test
    void unknownTopLevelFieldIsIgnoredAndEmptyCouponsAreValid() throws IOException {
        ObjectNode json = seed("duplicate_flight");
        assertThat(json.has("comment")).isTrue();
        json.withObject("metadata").withArray("coupons").removeAll();

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(((FlightMetadata) request.metadata()).coupons()).isEmpty();
        assertThat(violations(request)).isEmpty();
    }

    @Test
    void navanFeeKindsBindToTheEnum() throws IOException {
        CreateTransactionRequest trip = bind(seed("trip_fee"), CreateTransactionRequest.class);
        CreateTransactionRequest call = bind(seed("agent_call_fee"), CreateTransactionRequest.class);

        assertThat(((NavanFeeMetadata) trip.metadata()).feeKind()).isEqualTo(FeeKind.TRIP_FEE);
        assertThat(((NavanFeeMetadata) call.metadata()).feeKind()).isEqualTo(FeeKind.AGENT_CALL_FEE);
    }

    @Test
    void unknownTransactionTypeIsRejected() throws IOException {
        ObjectNode json = seed("flight").put("type", "cruise");

        assertThatThrownBy(() -> bind(json, CreateTransactionRequest.class)).isInstanceOf(InvalidTypeIdException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"loyalty_fee\"", "\" trip_fee \"", "0", "1"})
    void unknownFeeKindIsRejectedIncludingOrdinals(String feeKind) throws IOException {
        ObjectNode json = seed("trip_fee");
        json.withObject("metadata").set("fee_kind", mapper.readTree(feeKind));

        assertThatThrownBy(() -> bind(json, CreateTransactionRequest.class)).isInstanceOf(JacksonException.class);
    }

    @Test
    void hotelMetadataSentAsFlightFailsFlightValidation() throws IOException {
        ObjectNode json = seed("flight").set("metadata", seed("hotel").get("metadata"));

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(request.metadata()).isInstanceOf(FlightMetadata.class);
        assertThat(violations(request))
                .contains("metadata.origin", "metadata.destination", "metadata.fare", "metadata.coupons");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/total=\"220.00\"",
                "/currency=123",
                "/external_id=42",
                "/occurred_at=\"2026-03-11T15:00:00\"",
                "/occurred_at=0",
                "/occurred_at=1.5",
                "/occurred_at=\"+10000-01-01T00:00:00Z\"",
                "/occurred_at=\"0000-12-31T23:00:00Z\"",
                "/occurred_at=\"2026-03-11T06:40:00.1234567Z\"",
                "/type=0",
                "/external_id=true"
            })
    void wrongJsonTypesAndOffsetlessTimestampsAreRejected(String override) throws IOException {
        ObjectNode json = withOverride(seed("flight"), override);

        assertThatThrownBy(() -> bind(json, CreateTransactionRequest.class)).isInstanceOf(JacksonException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0001-01-01T00:00:00Z", "9999-12-31T23:59:59.999999+14:00"})
    void occurredAtAcceptsFourDigitYearsAtTheBoundaries(String occurredAt) throws IOException {
        CreateTransactionRequest request =
                bind(seed("flight").put("occurred_at", occurredAt), CreateTransactionRequest.class);

        assertThat(request.occurredAt().getYear()).isBetween(1, 9999);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2.5", "\"2\""})
    void hotelNightsMustBeAJsonInteger(String nights) throws IOException {
        ObjectNode json = seed("hotel");
        json.withObject("metadata").set("nights", mapper.readTree(nights));

        assertThatThrownBy(() -> bind(json, CreateTransactionRequest.class)).isInstanceOf(JacksonException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankRequiredStringsAreInvalid(String blank) throws IOException {
        ObjectNode json = seed("hotel").put("external_id", blank);
        first(json.withArray("tax_lines")).put("name", blank);
        json.withObject("metadata").withObject("address").put("city", blank);

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).contains("externalId", "taxLines[0].name", "metadata.address.city");
    }

    @Test
    void missingRequiredFieldsAreInvalid() throws IOException {
        ObjectNode json = seed("rail");
        json.remove("tax_lines");
        first(json.withObject("metadata").withArray("legs")).remove("departure");

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).contains("taxLines", "metadata.legs[0].departure");
    }

    @Test
    void hotelCheckOutMustBeAfterCheckIn() throws IOException {
        ObjectNode json = seed("hotel");
        json.withObject("metadata").put("check_out", "2026-03-11");

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).containsExactly("metadata.checkOutAfterCheckIn");
    }

    @Test
    void hotelExtrasHaveNoRequiredFieldsAndRoundTrip() throws IOException {
        ObjectNode json = seed("hotel");
        json.withObject("metadata").putArray("extras").addObject().put("description", "late checkout");

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).isEmpty();
        assertThat(mapper.writeValueAsString(((HotelMetadata) request.metadata()).extras()))
                .isEqualTo("[{\"description\":\"late checkout\"}]");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-03-13T09:00:00", "2026-03-13T09:00:00+01:00", "2026-03-13T08:00Z"})
    void railLegTimesAcceptIsoDateTimesWithOrWithoutOffset(String departure) throws IOException {
        ObjectNode json = seed("rail");
        first(json.withObject("metadata").withArray("legs")).put("departure", departure);

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).isEmpty();
        assertThat(mapper.readTree(mapper.writeValueAsString(request.metadata())))
                .isEqualTo(json.get("metadata"));
    }

    @Test
    void couponTimesMustBeIsoDateTimes() throws IOException {
        ObjectNode json = seed("flight");
        first(json.withObject("metadata").withArray("coupons")).put("departure", "tomorrow");

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(violations(request)).containsExactly("metadata.coupons[0].departure");
    }

    @Test
    void externalIdIsLimitedTo255Characters() throws IOException {
        CreateTransactionRequest atLimit =
                bind(seed("flight").put("external_id", "x".repeat(255)), CreateTransactionRequest.class);
        CreateTransactionRequest overLimit =
                bind(seed("flight").put("external_id", "x".repeat(256)), CreateTransactionRequest.class);

        assertThat(violations(atLimit)).isEmpty();
        assertThat(violations(overLimit)).containsExactly("externalId");
    }

    @Test
    void currencyMustBeThreeUppercaseLetters() throws IOException {
        CreateTransactionRequest request = bind(seed("flight").put("currency", "eur"), CreateTransactionRequest.class);

        assertThat(violations(request)).containsExactly("currency");
    }

    @Test
    void extraMetadataFieldsRoundTripUnchanged() throws IOException {
        ObjectNode json = seed("rail");
        ObjectNode metadata = json.withObject("metadata");
        metadata.put("booking_ref", "PNR-1");
        first(metadata.withArray("legs")).put("seat", "42A");
        first(metadata.withArray("legs")).putObject("operator").put("code", "SNCF");

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);
        JsonNode written = mapper.readTree(mapper.writeValueAsString(request.metadata()));

        assertThat(((RailMetadata) request.metadata()).additionalProperties()).containsEntry("booking_ref", "PNR-1");
        assertThat(written).isEqualTo(metadata);
    }

    @Test
    void extraMetadataDecimalsKeepScaleAndPrecision() {
        String json = """
                        {"type":"navan_fee","external_id":"x","currency":"EUR","occurred_at":"2026-03-10T08:00:00Z",
                         "total":1.00,"tax_lines":[],"fee_lines":[],
                         "metadata":{"fee_kind":"trip_fee","markup":220.00,"precise":12345678901234567890.123}}
                        """;

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(mapper.writeValueAsString(request.metadata()))
                .contains("\"markup\":220.00")
                .contains("\"precise\":12345678901234567890.123");
    }

    @ParameterizedTest
    @ValueSource(strings = {"flight", "hotel", "trip_fee"})
    void suppliedMetadataRoundTripsWithoutAddingNullOptionalFields(String seed) throws IOException {
        ObjectNode json = seed(seed);

        CreateTransactionRequest request = bind(json, CreateTransactionRequest.class);

        assertThat(mapper.readTree(mapper.writeValueAsString(request.metadata())))
                .isEqualTo(json.get("metadata"));
    }

    @Test
    void hotelDateHelperIsNotSerialized() throws IOException {
        HotelMetadata hotel = (HotelMetadata)
                bind(seed("hotel"), CreateTransactionRequest.class).metadata();

        assertThat(mapper.convertValue(hotel, Map.class)).doesNotContainKey("check_out_after_check_in");
    }

    private ObjectNode withOverride(ObjectNode json, String override) {
        String[] parts = override.substring(1).split("=", 2);
        return json.set(parts[0], mapper.readTree(parts[1]));
    }
}
