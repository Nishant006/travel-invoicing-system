package com.travel.invoicing.validation;

import com.travel.invoicing.AbstractJsonBindingTest;
import com.travel.invoicing.dto.request.TaxLineRequest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class DecimalDigitsValidatorTest extends AbstractJsonBindingTest {

    @ParameterizedTest
    @ValueSource(strings = {"0", "21.70", "21.700", "21.7", "1E+3", "99999999999999999.99"})
    void validAmounts(String amount) {
        assertThat(violations(new TaxLineRequest("VAT", null, new BigDecimal(amount))))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"21.705", "-1", "-0.01", "100000000000000000"})
    void invalidAmounts(String amount) {
        assertThat(violations(new TaxLineRequest("VAT", null, new BigDecimal(amount))))
                .containsExactly("amount");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.07", "0.070000", "0.123456", "999.999999"})
    void validRates(String rate) {
        assertThat(violations(new TaxLineRequest("VAT", new BigDecimal(rate), BigDecimal.ONE)))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0700001", "-0.07", "1000"})
    void invalidRates(String rate) {
        assertThat(violations(new TaxLineRequest("VAT", new BigDecimal(rate), BigDecimal.ONE)))
                .containsExactly("rate");
    }
}
