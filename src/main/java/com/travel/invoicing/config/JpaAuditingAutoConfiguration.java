package com.travel.invoicing.config;

import jakarta.persistence.EntityManagerFactory;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Spring Data JPA auditing fills {@code created_at} / {@code updated_at} (D34). Times come from one
 * UTC {@link Clock} (see {@link ClockConfiguration}), truncated to microseconds so a returned value
 * equals the stored {@code TIMESTAMPTZ}.
 *
 * <p>Registered as an auto-configuration (see {@code AutoConfiguration.imports}) so it is only
 * active when JPA is: {@code @ConditionalOnBean} is evaluated after Hibernate's auto-configuration,
 * and the app still starts without a database (scaffold {@code /health} test).
 */
@AutoConfiguration(after = HibernateJpaAutoConfiguration.class)
@ConditionalOnBean(EntityManagerFactory.class)
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaAuditingAutoConfiguration {

  @Bean
  DateTimeProvider auditingDateTimeProvider(Clock clock) {
    return () -> Optional.of(Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
  }
}
