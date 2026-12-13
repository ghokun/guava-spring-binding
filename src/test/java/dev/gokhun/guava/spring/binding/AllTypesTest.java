package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ArrayTable;
import com.google.common.collect.BiMap;
import com.google.common.collect.ClassToInstanceMap;
import com.google.common.collect.ConcurrentHashMultiset;
import com.google.common.collect.EnumBiMap;
import com.google.common.collect.EnumHashBiMap;
import com.google.common.collect.EnumMultiset;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableClassToInstanceMap;
import com.google.common.collect.ImmutableCollection;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.ImmutableMultiset;
import com.google.common.collect.ImmutableRangeMap;
import com.google.common.collect.ImmutableRangeSet;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.ImmutableSortedMultiset;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.LinkedHashMultiset;
import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.ListMultimap;
import com.google.common.collect.MinMaxPriorityQueue;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multiset;
import com.google.common.collect.MutableClassToInstanceMap;
import com.google.common.collect.Range;
import com.google.common.collect.RangeMap;
import com.google.common.collect.RangeSet;
import com.google.common.collect.RowSortedTable;
import com.google.common.collect.SetMultimap;
import com.google.common.collect.SortedMultiset;
import com.google.common.collect.SortedSetMultimap;
import com.google.common.collect.Table;
import com.google.common.collect.TreeBasedTable;
import com.google.common.collect.TreeMultimap;
import com.google.common.collect.TreeMultiset;
import com.google.common.collect.TreeRangeMap;
import com.google.common.collect.TreeRangeSet;
import com.google.common.graph.AbstractGraph;
import com.google.common.graph.AbstractValueGraph;
import com.google.common.graph.Graph;
import com.google.common.graph.ImmutableGraph;
import com.google.common.graph.ImmutableValueGraph;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.MutableValueGraph;
import com.google.common.graph.ValueGraph;
import com.google.common.hash.HashCode;
import com.google.common.net.HostAndPort;
import com.google.common.net.HostSpecifier;
import com.google.common.net.InternetDomainName;
import com.google.common.net.MediaType;
import com.google.common.primitives.ImmutableDoubleArray;
import com.google.common.primitives.ImmutableIntArray;
import com.google.common.primitives.ImmutableLongArray;
import com.google.common.primitives.UnsignedInteger;
import com.google.common.primitives.UnsignedLong;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * One record per family of Guava types: collections and multisets, maps and bimaps, multimaps,
 * tables, ranges, graphs (including the abstract base classes), primitive arrays and value types.
 */
class AllTypesTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
          .withUserConfiguration(Config.class);

  @ConfigurationProperties("c")
  record Collections(
      ImmutableCollection<String> immutableCollection,
      ImmutableMultiset<String> immutableMultiset,
      ImmutableSortedMultiset<String> immutableSortedMultiset,
      Multiset<String> multiset,
      HashMultiset<String> hashMultiset,
      LinkedHashMultiset<String> linkedHashMultiset,
      TreeMultiset<String> treeMultiset,
      SortedMultiset<String> sortedMultiset,
      ConcurrentHashMultiset<String> concurrentHashMultiset,
      EnumMultiset<DayOfWeek> enumMultiset,
      MinMaxPriorityQueue<Integer> minMaxPriorityQueue) {}

  @ConfigurationProperties("m")
  record Maps(
      ImmutableBiMap<String, Integer> immutableBiMap,
      BiMap<String, Integer> biMap,
      HashBiMap<String, Integer> hashBiMap,
      EnumBiMap<DayOfWeek, Thread.State> enumBiMap,
      EnumHashBiMap<DayOfWeek, String> enumHashBiMap,
      ImmutableClassToInstanceMap<Number> immutableClassToInstanceMap,
      ClassToInstanceMap<Number> classToInstanceMap,
      MutableClassToInstanceMap<Number> mutableClassToInstanceMap) {}

  @ConfigurationProperties("mm")
  record Multimaps(
      Multimap<String, Integer> multimap,
      ListMultimap<String, Integer> listMultimap,
      SetMultimap<String, Integer> setMultimap,
      SortedSetMultimap<String, Integer> sortedSetMultimap,
      ArrayListMultimap<String, Integer> arrayListMultimap,
      HashMultimap<String, Integer> hashMultimap,
      LinkedHashMultimap<String, Integer> linkedHashMultimap,
      LinkedListMultimap<String, Integer> linkedListMultimap,
      TreeMultimap<String, Integer> treeMultimap,
      ImmutableMultimap<String, Integer> immutableMultimap,
      ImmutableListMultimap<String, Integer> immutableListMultimap,
      ImmutableSetMultimap<String, Integer> immutableSetMultimap) {}

  @ConfigurationProperties("t")
  record Tables(
      Table<String, String, Integer> table,
      HashBasedTable<String, String, Integer> hashBasedTable,
      RowSortedTable<String, String, Integer> rowSortedTable,
      TreeBasedTable<String, String, Integer> treeBasedTable,
      ArrayTable<String, String, Integer> arrayTable,
      ImmutableTable<String, String, Integer> immutableTable) {}

  @ConfigurationProperties("r")
  record Ranges(
      Range<Integer> object,
      Range<Integer> text,
      Range<Duration> durations,
      Range<Integer> unbounded,
      RangeSet<Integer> rangeSet,
      TreeRangeSet<Integer> treeRangeSet,
      ImmutableRangeSet<Integer> immutableRangeSet,
      RangeMap<Integer, String> rangeMap,
      TreeRangeMap<Integer, String> treeRangeMap,
      ImmutableRangeMap<Integer, String> immutableRangeMap) {}

  @ConfigurationProperties("v")
  record Values(
      ImmutableIntArray ints,
      ImmutableLongArray longs,
      ImmutableDoubleArray doubles,
      com.google.common.base.Optional<Duration> optional,
      com.google.common.base.Optional<String> absent,
      HostAndPort hostAndPort,
      HostSpecifier hostSpecifier,
      InternetDomainName domain,
      MediaType mediaType,
      HashCode hash,
      UnsignedInteger unsignedInt,
      UnsignedLong unsignedLong) {}

  @ConfigurationProperties("g")
  record Graphs(
      Graph<String> graph,
      MutableGraph<String> mutableGraph,
      ImmutableGraph<String> immutableGraph,
      ValueGraph<String, Integer> valueGraph,
      MutableValueGraph<String, Integer> mutableValueGraph,
      ImmutableValueGraph<String, Integer> immutableValueGraph,
      AbstractGraph<String> abstractGraph,
      AbstractValueGraph<String, Integer> abstractValueGraph) {}

  @EnableConfigurationProperties({Graphs.class, Collections.class, Maps.class, Multimaps.class, Tables.class, Ranges.class, Values.class})
  static class Config {}

  @Test
  void collections() {
    runner
        .withPropertyValues(
            "c.immutable-collection=b,a",
            "c.immutable-multiset=a,b,a",
            "c.immutable-sorted-multiset=b,a,b",
            "c.multiset=a,a",
            "c.hash-multiset=a,a,b",
            "c.linked-hash-multiset=b,b,a",
            "c.tree-multiset=b,a,b",
            "c.sorted-multiset=b,a",
            "c.concurrent-hash-multiset=a,a",
            "c.enum-multiset=MONDAY,MONDAY,FRIDAY",
            "c.min-max-priority-queue=3,1,2")
        .run(
            ctx -> {
              Collections c = ctx.getBean(Collections.class);
              assertThat(c.immutableCollection()).isInstanceOf(ImmutableList.class).containsExactly("b", "a");
              assertThat(c.immutableMultiset()).isInstanceOf(ImmutableMultiset.class).hasSize(3);
              assertThat(c.immutableMultiset().count("a")).isEqualTo(2);
              assertThat(c.immutableSortedMultiset()).isInstanceOf(ImmutableSortedMultiset.class)
                  .containsExactly("a", "b", "b");
              assertThat(c.multiset().count("a")).isEqualTo(2);
              assertThat(c.hashMultiset()).isInstanceOf(HashMultiset.class).hasSize(3);
              assertThat(c.linkedHashMultiset()).isInstanceOf(LinkedHashMultiset.class).containsExactly("b", "b", "a");
              assertThat(c.treeMultiset()).isInstanceOf(TreeMultiset.class).containsExactly("a", "b", "b");
              assertThat(c.sortedMultiset()).isInstanceOf(SortedMultiset.class).containsExactly("a", "b");
              assertThat(c.concurrentHashMultiset()).isInstanceOf(ConcurrentHashMultiset.class).hasSize(2);
              assertThat(c.enumMultiset()).isInstanceOf(EnumMultiset.class).hasSize(3);
              assertThat(c.enumMultiset().count(DayOfWeek.MONDAY)).isEqualTo(2);
              assertThat(c.minMaxPriorityQueue()).isInstanceOf(MinMaxPriorityQueue.class);
              assertThat(c.minMaxPriorityQueue().peekFirst()).isEqualTo(1);
              assertThat(c.minMaxPriorityQueue().peekLast()).isEqualTo(3);
            });
  }

  @Test
  void maps() {
    runner
        .withPropertyValues(
            "m.immutable-bi-map.a=1", "m.immutable-bi-map.b=2",
            "m.bi-map.a=1", "m.bi-map.b=2",
            "m.hash-bi-map.a=1",
            "m.enum-bi-map.monday=NEW", "m.enum-bi-map.tuesday=RUNNABLE",
            "m.enum-hash-bi-map.monday=x", "m.enum-hash-bi-map.friday=y",
            "m.immutable-class-to-instance-map[java.lang.Integer]=1",
            "m.class-to-instance-map[java.lang.Long]=2",
            "m.mutable-class-to-instance-map[java.lang.Integer]=3")
        .run(
            ctx -> {
              Maps m = ctx.getBean(Maps.class);
              assertThat(m.immutableBiMap()).isInstanceOf(ImmutableBiMap.class);
              assertThat(m.immutableBiMap().inverse()).containsEntry(2, "b");
              assertThat(m.biMap()).isInstanceOf(HashBiMap.class);
              assertThat(m.biMap().inverse()).containsEntry(1, "a");
              assertThat(m.hashBiMap()).containsEntry("a", 1);
              assertThat(m.enumBiMap()).isInstanceOf(EnumBiMap.class).containsEntry(DayOfWeek.MONDAY, Thread.State.NEW);
              assertThat(m.enumHashBiMap()).isInstanceOf(EnumHashBiMap.class).containsEntry(DayOfWeek.FRIDAY, "y");
              assertThat(m.immutableClassToInstanceMap().getInstance(Integer.class)).isEqualTo(1);
              assertThat(m.classToInstanceMap().getInstance(Long.class)).isEqualTo(2L);
              assertThat(m.mutableClassToInstanceMap()).isInstanceOf(MutableClassToInstanceMap.class);
            });
  }

  @Test
  void multimaps() {
    String[] props = {
      "mm.%s.x=1,2,2", "mm.%s.y[0]=3"
    };
    String[] names = {"multimap", "list-multimap", "set-multimap", "sorted-set-multimap", "array-list-multimap",
      "hash-multimap", "linked-hash-multimap", "linked-list-multimap", "tree-multimap", "immutable-multimap",
      "immutable-list-multimap", "immutable-set-multimap"};
    java.util.List<String> all = new java.util.ArrayList<>();
    for (String n : names) for (String p : props) all.add(p.formatted(n));
    runner
        .withPropertyValues(all.toArray(String[]::new))
        .run(
            ctx -> {
              Multimaps m = ctx.getBean(Multimaps.class);
              assertThat(m.multimap()).isInstanceOf(ArrayListMultimap.class);
              assertThat(m.multimap().get("x")).containsExactly(1, 2, 2);
              assertThat(m.listMultimap().get("x")).containsExactly(1, 2, 2);
              assertThat(m.setMultimap()).isInstanceOf(SetMultimap.class);
              assertThat(m.setMultimap().get("x")).containsExactly(1, 2);
              assertThat(m.sortedSetMultimap().get("y")).containsExactly(3);
              assertThat(m.arrayListMultimap().get("x")).hasSize(3);
              assertThat(m.hashMultimap().get("x")).hasSize(2);
              assertThat(m.linkedHashMultimap().get("x")).containsExactly(1, 2);
              assertThat(m.linkedListMultimap().get("x")).hasSize(3);
              assertThat(m.treeMultimap().get("x")).containsExactly(1, 2);
              assertThat(m.immutableMultimap()).isInstanceOf(ImmutableMultimap.class);
              assertThat(m.immutableMultimap().get("x")).hasSize(3);
              assertThat(m.immutableListMultimap()).isInstanceOf(ImmutableListMultimap.class);
              assertThat(m.immutableListMultimap().get("y")).containsExactly(3);
              assertThat(m.immutableSetMultimap()).isInstanceOf(ImmutableSetMultimap.class);
              assertThat(m.immutableSetMultimap().get("x")).containsExactly(1, 2);
            });
  }

  @Test
  void tables() {
    java.util.List<String> all = new java.util.ArrayList<>();
    for (String n : new String[] {"table", "hash-based-table", "row-sorted-table", "tree-based-table", "array-table", "immutable-table"}) {
      all.add("t." + n + ".r1.c1=1");
      all.add("t." + n + ".r1.c2=2");
      all.add("t." + n + ".r2.c1=3");
    }
    runner
        .withPropertyValues(all.toArray(String[]::new))
        .run(
            ctx -> {
              Tables t = ctx.getBean(Tables.class);
              assertThat(t.table()).isInstanceOf(HashBasedTable.class);
              assertThat(t.table().get("r1", "c2")).isEqualTo(2);
              assertThat(t.hashBasedTable().get("r2", "c1")).isEqualTo(3);
              assertThat(t.rowSortedTable()).isInstanceOf(TreeBasedTable.class);
              assertThat(t.treeBasedTable().rowKeySet()).containsExactly("r1", "r2");
              assertThat(t.arrayTable()).isInstanceOf(ArrayTable.class);
              assertThat(t.arrayTable().get("r1", "c1")).isEqualTo(1);
              assertThat(t.arrayTable().get("r2", "c2")).isNull();
              assertThat(t.immutableTable()).isInstanceOf(ImmutableTable.class);
              assertThat(t.immutableTable().get("r1", "c2")).isEqualTo(2);
            });
  }

  @Test
  void ranges() {
    runner
        .withPropertyValues(
            "r.object.lower=1", "r.object.upper=5", "r.object.upper-bound-type=OPEN",
            "r.text=(1..10]",
            "r.durations=[1s..2m)",
            "r.unbounded=[3..+∞)",
            "r.range-set[0]=[1..3]", "r.range-set[1]=[2..5)", "r.range-set[2]=[10..11]",
            "r.tree-range-set=[1..2]",
            "r.immutable-range-set=[1..2], [5..6]",
            "r.range-map[0].range=[1..10)", "r.range-map[0].value=low",
            "r.range-map[1].range=[10..20]", "r.range-map[1].value=high",
            "r.tree-range-map[0].range=[1..10)", "r.tree-range-map[0].value=low",
            "r.immutable-range-map[0].range=[1..10)", "r.immutable-range-map[0].value=low")
        .run(
            ctx -> {
              Ranges r = ctx.getBean(Ranges.class);
              assertThat(r.object()).isEqualTo(Range.closedOpen(1, 5));
              assertThat(r.text()).isEqualTo(Range.openClosed(1, 10));
              assertThat(r.durations()).isEqualTo(Range.closedOpen(Duration.ofSeconds(1), Duration.ofMinutes(2)));
              assertThat(r.unbounded()).isEqualTo(Range.atLeast(3));
              assertThat(r.rangeSet()).isInstanceOf(TreeRangeSet.class);
              assertThat(r.rangeSet().asRanges()).containsExactly(Range.closedOpen(1, 5), Range.closed(10, 11));
              assertThat(r.treeRangeSet().contains(1)).isTrue();
              assertThat(r.immutableRangeSet()).isInstanceOf(ImmutableRangeSet.class);
              assertThat(r.immutableRangeSet().contains(5)).isTrue();
              assertThat(r.rangeMap().get(3)).isEqualTo("low");
              assertThat(r.rangeMap().get(15)).isEqualTo("high");
              assertThat(r.treeRangeMap().get(3)).isEqualTo("low");
              assertThat(r.immutableRangeMap()).isInstanceOf(ImmutableRangeMap.class);
              assertThat(r.immutableRangeMap().get(3)).isEqualTo("low");
            });
  }

  @Test
  void values() {
    runner
        .withPropertyValues(
            "v.ints=1,2,3", "v.longs[0]=4", "v.longs[1]=5", "v.doubles=1.5,2.5",
            "v.optional=3s",
            "v.host-and-port=example.com:8080",
            "v.host-specifier=example.com",
            "v.domain=www.example.co.uk",
            "v.media-type=application/json; charset=utf-8",
            "v.hash=cafebabe",
            "v.unsigned-int=4294967295",
            "v.unsigned-long=18446744073709551615")
        .run(
            ctx -> {
              Values v = ctx.getBean(Values.class);
              assertThat(v.ints()).isEqualTo(ImmutableIntArray.of(1, 2, 3));
              assertThat(v.longs()).isEqualTo(ImmutableLongArray.of(4, 5));
              assertThat(v.doubles()).isEqualTo(ImmutableDoubleArray.of(1.5, 2.5));
              assertThat(v.optional()).isEqualTo(com.google.common.base.Optional.of(Duration.ofSeconds(3)));
              assertThat(v.absent()).isNull();
              assertThat(v.hostAndPort()).isEqualTo(HostAndPort.fromParts("example.com", 8080));
              assertThat(v.hostSpecifier()).isEqualTo(HostSpecifier.fromValid("example.com"));
              assertThat(v.domain()).isEqualTo(InternetDomainName.from("www.example.co.uk"));
              assertThat(v.mediaType()).isEqualTo(MediaType.JSON_UTF_8);
              assertThat(v.hash()).isEqualTo(HashCode.fromString("cafebabe"));
              assertThat(v.unsignedInt()).isEqualTo(UnsignedInteger.MAX_VALUE);
              assertThat(v.unsignedLong()).isEqualTo(UnsignedLong.MAX_VALUE);
            });
  }

  @Test
  void graphs() {
    runner
        .withPropertyValues(
            "g.graph.a=b,c", "g.graph.b=c", "g.graph.c=",
            "g.mutable-graph.a=a",
            "g.immutable-graph.x=y",
            "g.value-graph.a.b=5", "g.value-graph.b.c=7",
            "g.mutable-value-graph.a.b=1",
            "g.immutable-value-graph.a.b=9",
            "g.abstract-graph.a=b",
            "g.abstract-value-graph.a.b=3")
        .run(
            ctx -> {
              Graphs g = ctx.getBean(Graphs.class);
              assertThat(g.graph().isDirected()).isTrue();
              assertThat(g.graph().successors("a")).containsExactlyInAnyOrder("b", "c");
              assertThat(g.graph().nodes()).containsExactlyInAnyOrder("a", "b", "c");
              assertThat(g.mutableGraph().hasEdgeConnecting("a", "a")).isTrue();
              assertThat(g.immutableGraph()).isInstanceOf(ImmutableGraph.class);
              assertThat(g.immutableGraph().hasEdgeConnecting("x", "y")).isTrue();
              assertThat(g.valueGraph().edgeValue("a", "b")).hasValue(5);
              assertThat(g.mutableValueGraph().edgeValue("a", "b")).hasValue(1);
              assertThat(g.immutableValueGraph()).isInstanceOf(ImmutableValueGraph.class);
              assertThat(g.immutableValueGraph().edgeValue("a", "b")).hasValue(9);
              assertThat(g.abstractGraph().hasEdgeConnecting("a", "b")).isTrue();
              assertThat(g.abstractValueGraph().edgeValue("a", "b")).hasValue(3);
            });
  }
}
