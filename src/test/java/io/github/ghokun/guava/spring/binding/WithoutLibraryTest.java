package io.github.ghokun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Negative tests: without this library on the context, Spring Boot cannot bind Guava immutable
 * types. These pin the original failure so a future Spring Boot that fixes it shows up here.
 */
class WithoutLibraryTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner().withUserConfiguration(Config.class);

  @ConfigurationProperties("app")
  record MapProps(ImmutableMap<String, String> map) {}

  @ConfigurationProperties("app")
  record ListProps(ImmutableList<String> list) {}

  @EnableConfigurationProperties({MapProps.class, ListProps.class})
  static class Config {}

  @Test
  void immutableMapFailsToInstantiate() {
    runner
        .withPropertyValues("app.map.a=1", "app.map.b=2")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasRootCauseInstanceOf(InstantiationException.class)
                    .hasStackTraceContaining("Could not instantiate Map type")
                    .hasStackTraceContaining("Failed to bind properties under 'app.map'"));
  }

  @Test
  void immutableListFailsToInstantiate() {
    runner
        .withPropertyValues("app.list[0]=a", "app.list[1]=b")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Could not instantiate Collection type")
                    .hasStackTraceContaining("Failed to bind properties under 'app.list'"));
  }
}
