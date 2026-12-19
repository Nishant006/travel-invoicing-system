package com.travel.invoicing.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.model.TaxLine;
import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** T2.4: money and rate limits measured by value (L118, D05, D11, OQ-2). */
class DecimalDigitsValidatorTest extends AbstractJsonBindingTest {

  @ParameterizedTest
  @ValueSource(strings = {"0", "21.70", "21.700", "21.7", "1E+3", "99999999999999999.99"})
  void validAmounts(String amount) {
    assertThat(violations(new TaxLine("VAT", null, new BigDecimal(amount)))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"21.705", "-1", "-0.01", "100000000000000000"})
  void invalidAmounts(String amount) {
    assertThat(violations(new TaxLine("VAT", null, new BigDecimal(amount))))
        .containsExactly("amount");
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "0.07", "0.070000", "0.123456", "999.999999"})
  void validRates(String rate) {
    assertThat(violations(new TaxLine("VAT", new BigDecimal(rate), BigDecimal.ONE))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"0.0700001", "-0.07", "1000"})
  void invalidRates(String rate) {
    assertThat(violations(new TaxLine("VAT", new BigDecimal(rate), BigDecimal.ONE)))
        .containsExactly("rate");
  }
}
