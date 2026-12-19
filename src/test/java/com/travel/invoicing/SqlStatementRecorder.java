package com.travel.invoicing;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Records every SQL statement Hibernate prepares, so integration tests can prove what reaches
 * PostgreSQL (bounded pages, row locks, index-friendly predicates) instead of trusting names.
 */
@TestConfiguration(proxyBeanMethods = false)
public class SqlStatementRecorder implements StatementInspector {

  private final List<String> statements = new CopyOnWriteArrayList<>();

  @Bean
  HibernatePropertiesCustomizer sqlStatementRecorderRegistration() {
    return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, this);
  }

  @Override
  public String inspect(String sql) {
    statements.add(sql.toLowerCase(Locale.ROOT));
    return sql;
  }

  public void clear() {
    statements.clear();
  }

  /** Lower-cased statements recorded since the last {@link #clear()}. */
  public List<String> statements() {
    return List.copyOf(statements);
  }
}
