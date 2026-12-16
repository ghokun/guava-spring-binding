package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSortedSet;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Missing, empty, default and invalid values for collections and maps, plus opt-out. */
class EdgeCaseTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
          .withUserConfiguration(Config.class);

  @ConfigurationProperties("p")
  record Props(
      ImmutableMap<String, String> map,
      ImmutableList<String> list,
      @DefaultValue({"a", "b"}) ImmutableList<String> defaultList,
      @DefaultValue({"1s", "2s"}) ImmutableList<Duration> durationDefault,
      ImmutableBiMap<String, Integer> biMap,
      ImmutableSortedSet<String> sortedSet,
      ImmutableMap<String, Integer> ints) {}

  @ConfigurationProperties("b")
  public static class BeanProps {
    private ImmutableMap<String, String> map = ImmutableMap.of("d", "1");
    private ImmutableList<String> list = ImmutableList.of("d");
    private ImmutableMap<String, String> noDefault;

    public ImmutableMap<String, String> getMap() { return map; }
    public void setMap(ImmutableMap<String, String> v) { this.map = v; }
    public ImmutableList<String> getList() { return list; }
    public void setList(ImmutableList<String> v) { this.list = v; }
    public ImmutableMap<String, String> getNoDefault() { return noDefault; }
    public void setNoDefault(ImmutableMap<String, String> v) { this.noDefault = v; }
  }

  @ConfigurationProperties("bare")
  record BareDefault(@DefaultValue ImmutableList<String> list) {}

  @EnableConfigurationProperties({Props.class, BeanProps.class})
  static class Config {}

  @EnableConfigurationProperties(BareDefault.class)
  static class BareConfig {}

  @Test
  void missingPropertiesAreNullInRecordsAndKeepJavaBeanDefaults() {
    runner.run(
        ctx -> {
          Props p = ctx.getBean(Props.class);
          assertThat(p.map()).isNull();
          assertThat(p.list()).isNull();
          BeanProps b = ctx.getBean(BeanProps.class);
          assertThat(b.getMap()).containsExactly(java.util.Map.entry("d", "1"));
          assertThat(b.getList()).containsExactly("d");
          assertThat(b.getNoDefault()).isNull();
        });
  }

  @Test
  void stringDefaultValuesAreConverted() {
    runner.run(
        ctx -> {
          Props p = ctx.getBean(Props.class);
          assertThat(p.defaultList()).isInstanceOf(ImmutableList.class).containsExactly("a", "b");
          assertThat(p.durationDefault())
              .containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));
        });
  }

  @Test
  void emptyValuesBindToEmptyCollections() {
    runner
        .withPropertyValues("p.map=", "p.list=", "b.map=", "b.list=", "b.no-default=")
        .run(
            ctx -> {
              Props p = ctx.getBean(Props.class);
              assertThat(p.map()).isInstanceOf(ImmutableMap.class).isEmpty();
              assertThat(p.list()).isInstanceOf(ImmutableList.class).isEmpty();
              BeanProps b = ctx.getBean(BeanProps.class);
              assertThat(b.getList()).isEmpty();
              assertThat(b.getNoDefault()).isInstanceOf(ImmutableMap.class).isEmpty();
            });
  }

  @Test
  void javaBeanListDefaultIsReplacedAndMapDefaultIsMerged() {
    // Same semantics as Spring Boot gives a plain Map / List field with an initial value.
    runner
        .withPropertyValues("b.map.x=1", "b.list[0]=x", "b.no-default.q=1")
        .run(
            ctx -> {
              BeanProps b = ctx.getBean(BeanProps.class);
              assertThat(b.getMap()).isInstanceOf(ImmutableMap.class).containsOnlyKeys("d", "x");
              assertThat(b.getList()).containsExactly("x");
              assertThat(b.getNoDefault()).containsOnlyKeys("q");
            });
  }

  @Test
  void relaxedKeysAreKeptAsGivenInMaps() {
    runner
        .withPropertyValues("p.map.a-b=1", "p.map.aB=2")
        .run(ctx -> assertThat(ctx.getBean(Props.class).map()).containsOnlyKeys("a-b", "aB"));
  }

  @Test
  void duplicateBiMapValuesFailWithPropertyNameInTheMessage() {
    runner
        .withPropertyValues("p.bi-map.a=1", "p.bi-map.b=1")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'p.bi-map'")
                    .hasStackTraceContaining("Cannot create ImmutableBiMap")
                    .hasStackTraceContaining("Multiple entries with same value"));
  }

  @Test
  void invalidElementsFailWithPropertyName() {
    runner
        .withPropertyValues("p.ints.a=zz")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'p.ints.a'")
                    .hasStackTraceContaining("zz"));
  }

  @Test
  void scalarValueForMapFailsWithPropertyName() {
    runner
        .withPropertyValues("p.map=foo")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'p.map'"));
  }

  @Test
  void sortedSetSortsCommaSeparatedValues() {
    runner
        .withPropertyValues("p.sorted-set=b,a")
        .run(ctx -> assertThat(ctx.getBean(Props.class).sortedSet()).containsExactly("a", "b"));
  }

  @Test
  void bareDefaultValueIsAKnownLimitation() {
    // Spring Boot instantiates the declared type itself for a bare @DefaultValue; no hook exists.
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
        .withUserConfiguration(BareConfig.class)
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Could not instantiate Collection type"));
  }

  @Test
  void canBeDisabledWithProperty() {
    runner
        .withPropertyValues("guava.spring.binding.enabled=false", "p.map.a=1")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Could not instantiate"));
  }

  @Test
  void individualPiecesCanBeReplacedByBeanName() {
    runner
        .withBean(
            "guavaBindHandlerAdvisor",
            org.springframework.boot.context.properties.ConfigurationPropertiesBindHandlerAdvisor
                .class,
            () -> handler -> handler)
        .withPropertyValues("p.map.a=1")
        .run(ctx -> assertThat(ctx).hasFailed());
  }
}
