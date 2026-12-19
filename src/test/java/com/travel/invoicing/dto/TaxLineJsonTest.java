package com.travel.invoicing.dto;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.TaxLineRequest;
import com.travel.invoicing.dto.response.TaxLineResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TaxLineJsonTest extends AbstractJsonBindingTest {

    @Test
    void writesPlainNumbersAndOmitsMissingRate() {
        String json = mapper.writeValueAsString(new TaxLineResponse("Airport tax", null, new BigDecimal("1E+3")));

        assertThat(json).isEqualTo("{\"name\":\"Airport tax\",\"amount\":1000}");
    }

    @Test
    void writesRateWithoutTrailingZerosAsStored() {
        TaxLineResponse line = new TaxLineResponse("VAT", new BigDecimal("0.070000"), new BigDecimal("21.70"));

        assertThat(mapper.writeValueAsString(line)).isEqualTo("{\"name\":\"VAT\",\"rate\":0.07,\"amount\":21.70}");
    }

    @Test
    void readsSnakeCaseLines() {
        TaxLineRequest line =
                mapper.readValue("{\"name\":\"VAT\",\"rate\":0.07,\"amount\":21.70}", TaxLineRequest.class);

        assertThat(line.rate()).isEqualByComparingTo("0.07");
        assertThat(line.amount()).isEqualByComparingTo("21.70");
    }
}
