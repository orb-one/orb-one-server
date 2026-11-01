package com.orbone.server;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

class OrbOneApplicationMigrationModeTests {

  @Test
  void closesContextAfterMigrationWhenMigrationOnlyModeIsEnabled() {
    ConfigurableApplicationContext applicationContext = mock(ConfigurableApplicationContext.class);
    ConfigurableEnvironment environment = mock(ConfigurableEnvironment.class);
    when(applicationContext.getEnvironment()).thenReturn(environment);
    when(environment.getProperty("app.migration-only.enabled", Boolean.class, false))
        .thenReturn(true);

    OrbOneApplication.closeAfterMigrationIfRequested(applicationContext);

    verify(applicationContext).close();
  }

  @Test
  void keepsContextRunningWhenMigrationOnlyModeIsDisabled() {
    ConfigurableApplicationContext applicationContext = mock(ConfigurableApplicationContext.class);
    ConfigurableEnvironment environment = mock(ConfigurableEnvironment.class);
    when(applicationContext.getEnvironment()).thenReturn(environment);
    when(environment.getProperty("app.migration-only.enabled", Boolean.class, false))
        .thenReturn(false);

    OrbOneApplication.closeAfterMigrationIfRequested(applicationContext);

    verify(applicationContext, never()).close();
  }
}
