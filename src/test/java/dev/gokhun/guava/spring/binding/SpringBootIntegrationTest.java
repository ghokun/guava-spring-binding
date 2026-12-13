package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableRangeSet;
import com.google.common.collect.ImmutableSortedSet;
import com.google.common.collect.ImmutableTable;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.SpringBootConfiguration;

/**
 * Full Spring Boot context: the auto-configuration is found through the {@code .imports} file, and
 * values come from {@code application.yml} and {@code application.properties} on the classpath.
 */
@SpringBootTest(classes = SpringBootIntegrationTest.App.class)
class SpringBootIntegrationTest {

  @SpringBootConfiguration
  @EnableAutoConfiguration
  @EnableConfigurationProperties(Sample.class)
  static class App {}

  @ConfigurationProperties("sample")
  record Sample(
      ImmutableList<String> names,
      ImmutableSortedSet<String> uniqueNames,
      ImmutableMap<String, Integer> ports,
      ImmutableListMultimap<String, String> tagsByOwner,
      ImmutableRangeSet<Integer> limits,
      ImmutableMap<String, Duration> timeouts,
      ImmutableTable<String, String, Integer> matrix) {}

  @Autowired Sample sample;

  @Test
  void bindsFromApplicationYmlAndProperties() {
    assertThat(sample.names()).containsExactly("alice", "bob", "alice");
    assertThat(sample.uniqueNames()).containsExactly("a", "b");
    assertThat(sample.ports()).containsEntry("https", 8443);
    assertThat(sample.tagsByOwner().get("alice")).containsExactly("a", "b");
    assertThat(sample.tagsByOwner().get("bob")).containsExactly("c");
    assertThat(sample.limits().contains(5)).isTrue();
    assertThat(sample.limits().contains(15)).isFalse();
    assertThat(sample.limits().contains(1000)).isTrue();
    assertThat(sample.timeouts().get("read")).isEqualTo(Duration.ofSeconds(30));
    assertThat(sample.matrix().get("r2", "c2")).isEqualTo(2);
  }
}
