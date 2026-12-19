package com.travel.invoicing.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.travel.invoicing.AbstractJsonBindingTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** T2.1 / T2.5: plain BigDecimal output and omitted null rate (D25). */
class TaxLineJsonTest extends AbstractJsonBindingTest {

  @Test
  void writesPlainNumbersAndOmitsMissingRate() {
    var json = mapper.writeValueAsString(new TaxLine("Airport tax", null, new BigDecimal("1E+3")));

    assertThat(json).isEqualTo("{\"name\":\"Airport tax\",\"amount\":1000}");
  }

  @Test
  void writesRateWithoutTrailingZerosAsStored() {
    var line = new TaxLine("VAT", new BigDecimal("0.070000"), new BigDecimal("21.70"));

    assertThat(mapper.writeValueAsString(line))
        .isEqualTo("{\"name\":\"VAT\",\"rate\":0.07,\"amount\":21.70}");
  }

  @Test
  void readsSnakeCaseLines() {
    var line = mapper.readValue("{\"name\":\"VAT\",\"rate\":0.07,\"amount\":21.70}", TaxLine.class);

    assertThat(line.rate()).isEqualByComparingTo("0.07");
    assertThat(line.amount()).isEqualByComparingTo("21.70");
  }
}
