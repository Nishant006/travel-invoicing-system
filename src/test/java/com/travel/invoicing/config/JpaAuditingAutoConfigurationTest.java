package com.travel.invoicing.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JpaAuditingAutoConfigurationTest {

  @Test
  void auditTimesAreTruncatedToTheMicrosecondsPostgresStores() {
    var clock = Clock.fixed(Instant.parse("2026-03-11T06:40:00.123456789Z"), ZoneOffset.UTC);

    var now = new JpaAuditingAutoConfiguration().auditingDateTimeProvider(clock).getNow();

    assertThat(now).contains(Instant.parse("2026-03-11T06:40:00.123456Z"));
  }
}
