package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ArrayTable;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.ImmutableRangeMap;
import com.google.common.collect.ImmutableRangeSet;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.ListMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Range;
import com.google.common.collect.RangeMap;
import com.google.common.collect.RangeSet;
import com.google.common.collect.RowSortedTable;
import com.google.common.collect.SetMultimap;
import com.google.common.collect.SortedSetMultimap;
import com.google.common.collect.Table;
import com.google.common.collect.TreeBasedTable;
import com.google.common.collect.TreeMultimap;
import com.google.common.collect.TreeRangeMap;
import com.google.common.collect.TreeRangeSet;
import com.google.common.graph.Graph;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.ImmutableGraph;
import com.google.common.graph.ImmutableValueGraph;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.MutableValueGraph;
import com.google.common.graph.ValueGraph;
import com.google.common.graph.ValueGraphBuilder;
import com.google.common.primitives.ImmutableDoubleArray;
import com.google.common.primitives.ImmutableIntArray;
import com.google.common.primitives.ImmutableLongArray;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.core.ResolvableType;

/**
 * Guava types that are neither a {@link Collection} nor a {@link Map}, so Spring Boot's binder
 * would treat them as JavaBeans. For each one, {@link GuavaBindHandler} binds a binder-friendly
 * <em>intermediate</em> type instead, and the {@code create} function builds the real value from it.
 */
final class GuavaDelegates {

  /** How to bind a type: the intermediate shape and how to turn it into the real value. */
  record Delegate(Function<ResolvableType, ResolvableType> intermediate, Function<Object, Object> create) {}

  static final Map<Class<?>, Delegate> DELEGATES = new LinkedHashMap<>();

  /**
   * Returns generic {@code index} of {@code type} viewed as {@code as}, as a detached type.
   *
   * <p>Detaching matters: {@code ResolvableType.forClassWithGenerics} resolves type variables by
   * <em>name</em>, so a generic that is still a variable (say a class's own {@code V}) would be
   * captured by the {@code V} of the {@code Map} it is nested in.
   */
  private static ResolvableType generic(ResolvableType type, Class<?> as, int index) {
    return detach(type.as(as).getGeneric(index));
  }

  private static ResolvableType detach(ResolvableType type) {
    Class<?> raw = type.resolve(Object.class);
    ResolvableType[] generics = type.getGenerics();
    if (generics.length == 0) {
      return ResolvableType.forClass(raw);
    }
    ResolvableType[] detached = new ResolvableType[generics.length];
    for (int i = 0; i < generics.length; i++) {
      detached[i] = detach(generics[i]);
    }
    return ResolvableType.forClassWithGenerics(raw, detached);
  }

  private static ResolvableType list(ResolvableType element) {
    return ResolvableType.forClassWithGenerics(List.class, element);
  }

  private static ResolvableType map(ResolvableType key, ResolvableType value) {
    return ResolvableType.forClassWithGenerics(Map.class, key, value);
  }

  /** {@code Multimap<K, V>} is bound as {@code Map<K, List<V>>}. */
  private static ResolvableType multimap(ResolvableType t) {
    return map(generic(t, Multimap.class, 0), list(generic(t, Multimap.class, 1)));
  }

  /** {@code Table<R, C, V>} is bound as {@code Map<R, Map<C, V>>}. */
  private static ResolvableType table(ResolvableType t) {
    return map(
        generic(t, Table.class, 0), map(generic(t, Table.class, 1), generic(t, Table.class, 2)));
  }

  /** {@code RangeSet<C>} is bound as {@code List<Range<C>>}. */
  private static ResolvableType rangeSet(ResolvableType t) {
    return list(ResolvableType.forClassWithGenerics(Range.class, generic(t, RangeSet.class, 0)));
  }

  /** {@code RangeMap<K, V>} is bound as {@code List<RangeEntry<K, V>>}. */
  private static ResolvableType rangeMap(ResolvableType t) {
    return list(
        ResolvableType.forClassWithGenerics(
            RangeEntry.class, generic(t, RangeMap.class, 0), generic(t, RangeMap.class, 1)));
  }

  /** {@code Graph<N>} is bound as an adjacency map {@code Map<N, List<N>>} (node to successors). */
  private static ResolvableType graph(ResolvableType t) {
    return map(generic(t, Graph.class, 0), list(generic(t, Graph.class, 0)));
  }

  /** {@code ValueGraph<N, V>} is bound as {@code Map<N, Map<N, V>>} (node to successor to value). */
  private static ResolvableType valueGraph(ResolvableType t) {
    return map(
        generic(t, ValueGraph.class, 0),
        map(generic(t, ValueGraph.class, 0), generic(t, ValueGraph.class, 1)));
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static MutableGraph<Object> mutableGraph(Object source) {
    MutableGraph<Object> graph = GraphBuilder.directed().allowsSelfLoops(true).build();
    ((Map<Object, List<Object>>) source)
        .forEach(
            (node, successors) -> {
              graph.addNode(node);
              successors.forEach(successor -> graph.putEdge(node, successor));
            });
    return graph;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static MutableValueGraph<Object, Object> mutableValueGraph(Object source) {
    MutableValueGraph<Object, Object> graph =
        ValueGraphBuilder.directed().allowsSelfLoops(true).build();
    ((Map<Object, Map<Object, Object>>) source)
        .forEach(
            (node, successors) -> {
              graph.addNode(node);
              successors.forEach((successor, value) -> graph.putEdgeValue(node, successor, value));
            });
    return graph;
  }

  private static void put(Class<?> type, Function<ResolvableType, ResolvableType> shape, Function<Object, Object> create) {
    DELEGATES.put(type, new Delegate(shape, create));
  }

  @SuppressWarnings("unchecked")
  private static <A, B> Function<Object, Object> from(Function<A, B> f) {
    return source -> f.apply((A) source);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <M extends Multimap> M fill(M target, Object source) {
    ((Map<Object, Collection<Object>>) source).forEach((k, vs) -> target.putAll(k, vs));
    return target;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <T extends Table> T fillTable(T target, Object source) {
    ((Map<Object, Map<Object, Object>>) source)
        .forEach((r, row) -> row.forEach((c, v) -> target.put(r, c, v)));
    return target;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ImmutableTable<?, ?, ?> immutableTable(Object source) {
    ImmutableTable.Builder builder = ImmutableTable.builder();
    ((Map<Object, Map<Object, Object>>) source)
        .forEach((r, row) -> row.forEach((c, v) -> builder.put(r, c, v)));
    return builder.build();
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ArrayTable<?, ?, ?> arrayTable(Object source) {
    Map<Object, Map<Object, Object>> rows = (Map<Object, Map<Object, Object>>) source;
    java.util.Set<Object> columns = new java.util.LinkedHashSet<>();
    rows.values().forEach(row -> columns.addAll(row.keySet()));
    ArrayTable table = ArrayTable.create(rows.keySet(), columns);
    rows.forEach((r, row) -> row.forEach((c, v) -> table.put(r, c, v)));
    return table;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <S extends RangeSet> S fillRangeSet(S target, Object source) {
    ((List<Range>) source).forEach(target::add);
    return target;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <M extends RangeMap> M fillRangeMap(M target, Object source) {
    ((List<RangeEntry>) source).forEach(e -> target.put(e.range(), e.value()));
    return target;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ImmutableRangeMap<?, ?> immutableRangeMap(Object source) {
    ImmutableRangeMap.Builder builder = ImmutableRangeMap.builder();
    ((List<RangeEntry>) source).forEach(e -> builder.put(e.range(), e.value()));
    return builder.build();
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ImmutableRangeSet<?> immutableRangeSet(Object source) {
    return ImmutableRangeSet.copyOf((Iterable) source);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ImmutableMultimap<?, ?> immutableMultimap(
      ImmutableMultimap.Builder builder, Object source) {
    ((Map<Object, Collection<Object>>) source).forEach(builder::putAll);
    return builder.build();
  }

  static {
    // Multimaps
    put(Multimap.class, GuavaDelegates::multimap, source -> fill(ArrayListMultimap.create(), source));
    put(ListMultimap.class, GuavaDelegates::multimap, source -> fill(ArrayListMultimap.create(), source));
    put(SetMultimap.class, GuavaDelegates::multimap, source -> fill(LinkedHashMultimap.create(), source));
    put(SortedSetMultimap.class, GuavaDelegates::multimap, source -> fill(TreeMultimap.create(), source));
    put(ArrayListMultimap.class, GuavaDelegates::multimap, source -> fill(ArrayListMultimap.create(), source));
    put(HashMultimap.class, GuavaDelegates::multimap, source -> fill(HashMultimap.create(), source));
    put(LinkedHashMultimap.class, GuavaDelegates::multimap, source -> fill(LinkedHashMultimap.create(), source));
    put(LinkedListMultimap.class, GuavaDelegates::multimap, source -> fill(LinkedListMultimap.create(), source));
    put(TreeMultimap.class, GuavaDelegates::multimap, source -> fill(TreeMultimap.create(), source));
    put(ImmutableMultimap.class, GuavaDelegates::multimap, source -> immutableMultimap(ImmutableListMultimap.builder(), source));
    put(ImmutableListMultimap.class, GuavaDelegates::multimap, source -> immutableMultimap(ImmutableListMultimap.builder(), source));
    put(ImmutableSetMultimap.class, GuavaDelegates::multimap, source -> immutableMultimap(ImmutableSetMultimap.builder(), source));

    // Tables
    put(Table.class, GuavaDelegates::table, source -> fillTable(HashBasedTable.create(), source));
    put(HashBasedTable.class, GuavaDelegates::table, source -> fillTable(HashBasedTable.create(), source));
    put(RowSortedTable.class, GuavaDelegates::table, source -> fillTable(TreeBasedTable.create(), source));
    put(TreeBasedTable.class, GuavaDelegates::table, source -> fillTable(TreeBasedTable.create(), source));
    put(ArrayTable.class, GuavaDelegates::table, GuavaDelegates::arrayTable);
    put(ImmutableTable.class, GuavaDelegates::table, GuavaDelegates::immutableTable);

    // Ranges
    put(
        Range.class,
        t -> ResolvableType.forClassWithGenerics(RangeSpec.class, generic(t, Range.class, 0)),
        from((RangeSpec<?> spec) -> spec.toRange()));
    put(RangeSet.class, GuavaDelegates::rangeSet, source -> fillRangeSet(TreeRangeSet.create(), source));
    put(TreeRangeSet.class, GuavaDelegates::rangeSet, source -> fillRangeSet(TreeRangeSet.create(), source));
    put(ImmutableRangeSet.class, GuavaDelegates::rangeSet, GuavaDelegates::immutableRangeSet);
    put(RangeMap.class, GuavaDelegates::rangeMap, source -> fillRangeMap(TreeRangeMap.create(), source));
    put(TreeRangeMap.class, GuavaDelegates::rangeMap, source -> fillRangeMap(TreeRangeMap.create(), source));
    put(ImmutableRangeMap.class, GuavaDelegates::rangeMap, GuavaDelegates::immutableRangeMap);

    // Graphs (directed, self-loops allowed)
    put(Graph.class, GuavaDelegates::graph, GuavaDelegates::mutableGraph);
    put(MutableGraph.class, GuavaDelegates::graph, GuavaDelegates::mutableGraph);
    put(ImmutableGraph.class, GuavaDelegates::graph, source -> ImmutableGraph.copyOf(mutableGraph(source)));
    put(ValueGraph.class, GuavaDelegates::valueGraph, GuavaDelegates::mutableValueGraph);
    put(MutableValueGraph.class, GuavaDelegates::valueGraph, GuavaDelegates::mutableValueGraph);
    put(ImmutableValueGraph.class, GuavaDelegates::valueGraph, source -> ImmutableValueGraph.copyOf(mutableValueGraph(source)));

    // Primitive arrays
    put(ImmutableIntArray.class, t -> list(ResolvableType.forClass(Integer.class)), from((Collection<Integer> c) -> ImmutableIntArray.copyOf(c)));
    put(ImmutableLongArray.class, t -> list(ResolvableType.forClass(Long.class)), from((Collection<Long> c) -> ImmutableLongArray.copyOf(c)));
    put(ImmutableDoubleArray.class, t -> list(ResolvableType.forClass(Double.class)), from((Collection<Double> c) -> ImmutableDoubleArray.copyOf(c)));

    // Guava's Optional is bound as its content
    put(
        com.google.common.base.Optional.class,
        t -> generic(t, com.google.common.base.Optional.class, 0),
        com.google.common.base.Optional::of);
  }

  static boolean supports(Class<?> type) {
    return DELEGATES.containsKey(type);
  }

  private GuavaDelegates() {}
}
