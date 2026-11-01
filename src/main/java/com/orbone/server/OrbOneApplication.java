package com.orbone.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OrbOneApplication {

  public static void main(String[] args) {
    ConfigurableApplicationContext context = SpringApplication.run(OrbOneApplication.class, args);
    closeAfterMigrationIfRequested(context);
  }

  static void closeAfterMigrationIfRequested(ConfigurableApplicationContext context) {
    boolean migrationOnly =
        context.getEnvironment().getProperty("app.migration-only.enabled", Boolean.class, false);
    if (migrationOnly) {
      context.close();
    }
  }
}
