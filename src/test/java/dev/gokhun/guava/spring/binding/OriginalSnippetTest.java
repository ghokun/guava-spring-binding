package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedMap;
import com.google.common.collect.ImmutableSortedSet;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindHandlerAdvisor;
import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.AbstractBindHandler;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.converter.Converter;

/**
 * The original Stack Overflow snippet, unmodified apart from being nested here, run against the
 * current Spring Boot. Documents what it gets right (the five types, in records) and the two things
 * this library changes: it matches converters by declared type hierarchy, and it covers any
 * {@code ImmutableMap} subtype with a single {@code ImmutableMap} converter.
 */
class OriginalSnippetTest {

  // ---- verbatim from the answer ------------------------------------------------------------
  static class ConfigurationPropertiesConfig {
    @Bean
    @ConfigurationPropertiesBinding
    static Converter<Collection<?>, ImmutableList<?>> immutableListConverter() {
      return ImmutableList::copyOf;
    }

    @Bean
    @ConfigurationPropertiesBinding
    static Converter<Collection<?>, ImmutableSet<?>> immutableSetConverter() {
      return ImmutableSet::copyOf;
    }

    @Bean
    @ConfigurationPropertiesBinding
    static Converter<Collection<?>, ImmutableSortedSet<?>> immutableSortedSetConverter() {
      return ImmutableSortedSet::copyOf;
    }

    @Bean
    @ConfigurationPropertiesBinding
    static Converter<Map<?, ?>, ImmutableMap<?, ?>> immutableMapConverter() {
      return ImmutableMap::copyOf;
    }

    @Bean
    @ConfigurationPropertiesBinding
    static Converter<Map<?, ?>, ImmutableSortedMap<?, ?>> immutableSortedMapConverter() {
      return ImmutableSortedMap::copyOf;
    }

    @Bean
    ConfigurationPropertiesBindHandlerAdvisor immutableMapBindHandlerAdvisor() {
      return new ImmutableMapBindHandlerAdvisor();
    }

    private static final class ImmutableMapBindHandlerAdvisor
        implements ConfigurationPropertiesBindHandlerAdvisor {
      @Override
      public BindHandler apply(BindHandler bindHandler) {
        return new ImmutableMapBindHandler(bindHandler);
      }
    }

    private static final class ImmutableMapBindHandler extends AbstractBindHandler {
      ImmutableMapBindHandler(BindHandler parent) {
        super(parent);
      }

      @Override
      @SuppressWarnings("unchecked")
      public <T> Bindable<T> onStart(
          ConfigurationPropertyName name, Bindable<T> target, BindContext context) {
        if (target.getValue() == null
            && ImmutableMap.class.isAssignableFrom(target.getType().resolve(Object.class))) {
          return super.onStart(
              name, target.withSuppliedValue(() -> (T) new LinkedHashMap<>()), context);
        }
        return super.onStart(name, target, context);
      }
    }
  }
  // ---- end of snippet ------------------------------------------------------------------------

  @ConfigurationProperties("app")
  record Props(
      ImmutableList<String> list,
      ImmutableSet<Integer> set,
      ImmutableSortedSet<String> sortedSet,
      ImmutableMap<String, Integer> map,
      ImmutableSortedMap<String, Integer> sortedMap) {}

  @ConfigurationProperties("bi")
  record BiProps(ImmutableBiMap<String, Integer> biMap) {}

  @EnableConfigurationProperties({Props.class, BiProps.class})
  static class PropsConfig {}

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(ConfigurationPropertiesConfig.class, PropsConfig.class);

  @Test
  void worksAsIsForTheFiveTypesInARecordOnCurrentSpringBoot() {
    runner
        .withPropertyValues(
            "app.list=b,a", "app.set[0]=2", "app.set[1]=1", "app.sorted-set=z,a",
            "app.map.x=1", "app.sorted-map.z=1", "app.sorted-map.a=2")
        .run(
            ctx -> {
              Props p = ctx.getBean(Props.class);
              assertThat(p.list()).containsExactly("b", "a");
              assertThat(p.set()).containsExactly(2, 1);
              assertThat(p.sortedSet()).containsExactly("a", "z");
              assertThat(p.map()).containsEntry("x", 1);
              assertThat(p.sortedMap()).isInstanceOf(ImmutableSortedMap.class).containsKeys("a", "z");
            });
  }

  @Test
  void immutableBiMapIsNotCoveredBySnippet() {
    // The handler's isAssignableFrom check does supply a placeholder for ImmutableBiMap, but no
    // converter targets ImmutableBiMap (Spring does not apply a Converter<Map, ImmutableMap> to a
    // subtype target), so conversion falls back to MapToMapConverter, which tries to instantiate
    // ImmutableBiMap. This library registers a converter per exact type instead.
    runner
        .withPropertyValues("bi.bi-map.a=1")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'bi.bi-map'")
                    .hasStackTraceContaining(
                        "Could not instantiate Map type: com.google.common.collect.ImmutableBiMap"));
  }
}
