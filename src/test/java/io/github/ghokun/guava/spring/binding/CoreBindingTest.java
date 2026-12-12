package io.github.ghokun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedMap;
import com.google.common.collect.ImmutableSortedSet;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** The five v1 types, in record and JavaBean form, in every supported binding form. */
class CoreBindingTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
          .withUserConfiguration(Config.class);

  @ConfigurationProperties("app")
  record RecordProps(
      ImmutableList<String> list,
      ImmutableSet<Integer> set,
      ImmutableSortedSet<String> sortedSet,
      ImmutableMap<String, Integer> map,
      ImmutableSortedMap<String, String> sortedMap) {}

  @ConfigurationProperties("bean")
  public static class BeanProps {
    private ImmutableList<String> list;
    private ImmutableSet<Integer> set;
    private ImmutableSortedSet<String> sortedSet;
    private ImmutableMap<String, Integer> map;
    private ImmutableSortedMap<String, String> sortedMap;

    public ImmutableList<String> getList() { return list; }
    public void setList(ImmutableList<String> v) { this.list = v; }
    public ImmutableSet<Integer> getSet() { return set; }
    public void setSet(ImmutableSet<Integer> v) { this.set = v; }
    public ImmutableSortedSet<String> getSortedSet() { return sortedSet; }
    public void setSortedSet(ImmutableSortedSet<String> v) { this.sortedSet = v; }
    public ImmutableMap<String, Integer> getMap() { return map; }
    public void setMap(ImmutableMap<String, Integer> v) { this.map = v; }
    public ImmutableSortedMap<String, String> getSortedMap() { return sortedMap; }
    public void setSortedMap(ImmutableSortedMap<String, String> v) { this.sortedMap = v; }
  }

  @ConfigurationProperties("nested")
  record NestedProps(
      ImmutableMap<String, ImmutableList<Duration>> durations,
      ImmutableMap<String, ImmutableMap<String, Integer>> maps,
      ImmutableList<ImmutableList<Integer>> grid,
      ImmutableMap<String, ImmutableSortedSet<String>> groups) {}

  @EnableConfigurationProperties({RecordProps.class, BeanProps.class, NestedProps.class})
  static class Config {}

  private static final String[] INDEXED = {
    "app.list[0]=b", "app.list[1]=a", "app.list[2]=b",
    "app.set[0]=3", "app.set[1]=1", "app.set[2]=3",
    "app.sorted-set[0]=z", "app.sorted-set[1]=a",
    "app.map.zeta=1", "app.map.alpha=2",
    "app.sorted-map.zeta=Z", "app.sorted-map.alpha=A"
  };

  private static final String[] COMMA = {
    "app.list=b,a,b", "app.set=3,1,3", "app.sorted-set=z,a",
    "app.map.zeta=1", "app.map.alpha=2", "app.sorted-map.zeta=Z", "app.sorted-map.alpha=A"
  };

  private static void assertRecord(RecordProps p) {
    assertThat(p.list()).isInstanceOf(ImmutableList.class).containsExactly("b", "a", "b");
    assertThat(p.set()).isInstanceOf(ImmutableSet.class).containsExactly(3, 1);
    assertThat(p.sortedSet()).isInstanceOf(ImmutableSortedSet.class).containsExactly("a", "z");
    assertThat(p.map()).isInstanceOf(ImmutableMap.class).containsExactly(
        java.util.Map.entry("zeta", 1), java.util.Map.entry("alpha", 2));
    assertThat(p.sortedMap()).isInstanceOf(ImmutableSortedMap.class).containsExactly(
        java.util.Map.entry("alpha", "A"), java.util.Map.entry("zeta", "Z"));
  }

  @Test
  void recordIndexedAndNestedKeys() {
    runner.withPropertyValues(INDEXED).run(ctx -> assertRecord(ctx.getBean(RecordProps.class)));
  }

  @Test
  void recordCommaSeparated() {
    runner.withPropertyValues(COMMA).run(ctx -> assertRecord(ctx.getBean(RecordProps.class)));
  }

  @Test
  void recordYaml() {
    String yaml =
        """
        app:
          list: [b, a, b]
          set:
            - 3
            - 1
            - 3
          sorted-set: z, a
          map:
            zeta: 1
            alpha: 2
          sorted-map:
            zeta: Z
            alpha: A
        """;
    Yaml.with(runner, yaml).run(ctx -> assertRecord(ctx.getBean(RecordProps.class)));
  }

  @Test
  void javaBean() {
    runner
        .withPropertyValues(
            java.util.Arrays.stream(INDEXED)
                .map(s -> s.replaceFirst("^app\\.", "bean."))
                .toArray(String[]::new))
        .run(
            ctx -> {
              BeanProps p = ctx.getBean(BeanProps.class);
              assertThat(p.getList()).isInstanceOf(ImmutableList.class).containsExactly("b", "a", "b");
              assertThat(p.getSet()).isInstanceOf(ImmutableSet.class).containsExactly(3, 1);
              assertThat(p.getSortedSet()).isInstanceOf(ImmutableSortedSet.class).containsExactly("a", "z");
              assertThat(p.getMap()).isInstanceOf(ImmutableMap.class).containsEntry("alpha", 2);
              assertThat(p.getSortedMap()).isInstanceOf(ImmutableSortedMap.class).containsKeys("alpha", "zeta");
            });
  }

  @Test
  void elementsAreConvertedToGenericTypes() {
    runner
        .withPropertyValues(
            "nested.durations.short=1s,2s",
            "nested.durations.long[0]=1m",
            "nested.durations.long[1]=2h",
            "nested.maps.a.x=1",
            "nested.maps.a.y=2",
            "nested.maps.b.z=3",
            "nested.grid[0]=1,2",
            "nested.grid[1]=3",
            "nested.groups.g1=b,a")
        .run(
            ctx -> {
              NestedProps p = ctx.getBean(NestedProps.class);
              assertThat(p.durations()).containsOnlyKeys("short", "long");
              assertThat(p.durations().get("short"))
                  .isInstanceOf(ImmutableList.class)
                  .containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));
              assertThat(p.durations().get("long"))
                  .containsExactly(Duration.ofMinutes(1), Duration.ofHours(2));
              assertThat(p.maps()).isInstanceOf(ImmutableMap.class);
              assertThat(p.maps().get("a")).isInstanceOf(ImmutableMap.class).containsEntry("y", 2);
              assertThat(p.maps().get("b")).containsExactly(java.util.Map.entry("z", 3));
              assertThat(p.grid()).containsExactly(ImmutableList.of(1, 2), ImmutableList.of(3));
              assertThat(p.groups().get("g1")).isInstanceOf(ImmutableSortedSet.class).containsExactly("a", "b");
            });
  }
}
