package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableRangeSet;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Multimap;
import com.google.common.collect.Range;
import com.google.common.net.HostAndPort;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Guava types nested in each other, JavaBean binding of the non-collection types, YAML and error messages. */
class CompositionTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
          .withUserConfiguration(Config.class);

  @ConfigurationProperties("n")
  record Nested(
      ImmutableMap<String, ImmutableListMultimap<String, Duration>> mapOfMultimaps,
      ImmutableList<Range<Integer>> listOfRanges,
      ImmutableMap<String, ImmutableTable<String, String, Integer>> mapOfTables,
      Multimap<String, ImmutableSet<Integer>> multimapOfSets,
      ImmutableMap<String, HostAndPort> hosts,
      ImmutableSetMultimap<String, Range<Integer>> multimapOfRanges) {}

  @ConfigurationProperties("bean")
  public static class BeanProps {
    private ImmutableListMultimap<String, Integer> multimap;
    private ImmutableTable<String, String, String> table = ImmutableTable.of("d", "d", "d");
    private ImmutableRangeSet<Integer> rangeSet;
    private Range<Integer> range;

    public ImmutableListMultimap<String, Integer> getMultimap() { return multimap; }
    public void setMultimap(ImmutableListMultimap<String, Integer> v) { this.multimap = v; }
    public ImmutableTable<String, String, String> getTable() { return table; }
    public void setTable(ImmutableTable<String, String, String> v) { this.table = v; }
    public ImmutableRangeSet<Integer> getRangeSet() { return rangeSet; }
    public void setRangeSet(ImmutableRangeSet<Integer> v) { this.rangeSet = v; }
    public Range<Integer> getRange() { return range; }
    public void setRange(Range<Integer> v) { this.range = v; }
  }

  @ConfigurationProperties("bad")
  record Bad(
      Range<Integer> range,
      HostAndPort host,
      ImmutableListMultimap<String, Integer> multimap) {}

  @EnableConfigurationProperties({Nested.class, BeanProps.class})
  static class Config {}

  @EnableConfigurationProperties(Bad.class)
  static class BadConfig {}

  @Test
  void guavaTypesNestedInGuavaTypes() {
    runner
        .withPropertyValues(
            "n.map-of-multimaps.a.x=1s,2s",
            "n.map-of-multimaps.a.y=3m",
            "n.map-of-multimaps.b.z=4h",
            "n.list-of-ranges=[1..2],(5..9]",
            "n.map-of-tables.t1.r.c=1",
            "n.multimap-of-sets.k=1,2,2",
            "n.hosts.a=a.example.com:80",
            "n.multimap-of-ranges.k=[1..2],[3..4]")
        .run(
            ctx -> {
              Nested n = ctx.getBean(Nested.class);
              assertThat(n.mapOfMultimaps()).isInstanceOf(ImmutableMap.class);
              assertThat(n.mapOfMultimaps().get("a")).isInstanceOf(ImmutableListMultimap.class);
              assertThat(n.mapOfMultimaps().get("a").get("x"))
                  .containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));
              assertThat(n.mapOfMultimaps().get("b").get("z")).containsExactly(Duration.ofHours(4));
              assertThat(n.listOfRanges())
                  .containsExactly(Range.closed(1, 2), Range.openClosed(5, 9));
              assertThat(n.mapOfTables().get("t1")).isInstanceOf(ImmutableTable.class);
              assertThat(n.mapOfTables().get("t1").get("r", "c")).isEqualTo(1);
              // each *value* of the multimap is itself an ImmutableSet
              assertThat(n.multimapOfSets().get("k"))
                  .containsExactly(ImmutableSet.of(1), ImmutableSet.of(2), ImmutableSet.of(2))
                  .allSatisfy(v -> assertThat(v).isInstanceOf(ImmutableSet.class));
              assertThat(n.hosts().get("a")).isEqualTo(HostAndPort.fromParts("a.example.com", 80));
              assertThat(n.multimapOfRanges().get("k"))
                  .containsExactly(Range.closed(1, 2), Range.closed(3, 4));
            });
  }

  @Test
  void javaBeanSettersAndDefaults() {
    runner
        .withPropertyValues(
            "bean.multimap.a[0]=1",
            "bean.multimap.a[1]=2",
            "bean.range-set=[1..3],[7..9]",
            "bean.range=[1..+∞)")
        .run(
            ctx -> {
              BeanProps b = ctx.getBean(BeanProps.class);
              assertThat(b.getMultimap().get("a")).containsExactly(1, 2);
              assertThat(b.getRangeSet().contains(8)).isTrue();
              assertThat(b.getRange()).isEqualTo(Range.atLeast(1));
              // untouched default of a type the binder cannot instantiate itself
              assertThat(b.getTable().get("d", "d")).isEqualTo("d");
            });
  }

  @Test
  void boundValueReplacesNonMapDefault() {
    runner
        .withPropertyValues("bean.table.r1.c1=x")
        .run(
            ctx -> {
              ImmutableTable<String, String, String> t = ctx.getBean(BeanProps.class).getTable();
              assertThat(t.cellSet()).hasSize(1);
              assertThat(t.get("r1", "c1")).isEqualTo("x");
            });
  }

  @Test
  void yaml() {
    String yaml =
        """
        bean:
          multimap:
            a: [1, 2]
            b: 3
          table:
            r1:
              c1: x
          range-set:
            - "[1..3]"
            - "(5..6)"
          range:
            lower: 2
            upper: 4
            upper-bound-type: OPEN
        """;
    Yaml.with(runner, yaml)
        .run(
            ctx -> {
              BeanProps b = ctx.getBean(BeanProps.class);
              assertThat(b.getMultimap().get("a")).containsExactly(1, 2);
              assertThat(b.getMultimap().get("b")).containsExactly(3);
              assertThat(b.getTable().get("r1", "c1")).isEqualTo("x");
              assertThat(b.getRangeSet().asRanges())
                  .containsExactly(Range.closed(1, 3), Range.open(5, 6));
              assertThat(b.getRange()).isEqualTo(Range.closedOpen(2, 4));
            });
  }

  private ApplicationContextRunner bad() {
    return new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
        .withUserConfiguration(BadConfig.class);
  }

  @Test
  void invalidRangeNamesTheProperty() {
    bad().withPropertyValues("bad.range=1 to 5")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'bad.range'")
                    .hasStackTraceContaining("Invalid range '1 to 5'"));
  }

  @Test
  void invalidHostAndPortNamesTheProperty() {
    bad().withPropertyValues("bad.host=example.com:99999")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'bad.host'")
                    .hasStackTraceContaining("Cannot parse 'example.com:99999' as HostAndPort"));
  }

  @Test
  void invalidMultimapElementNamesTheProperty() {
    bad().withPropertyValues("bad.multimap.k=1,two")
        .run(
            ctx ->
                assertThat(ctx)
                    .hasFailed()
                    .getFailure()
                    .hasStackTraceContaining("Failed to bind properties under 'bad.multimap.k'")
                    .hasStackTraceContaining("two"));
  }
}
