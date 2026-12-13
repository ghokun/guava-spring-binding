package dev.gokhun.guava.spring.binding;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registry of the Guava types this library binds, keyed by <em>class name</em>.
 *
 * <p>Nothing here references a Guava class: types are strings and each group of types is built by a
 * {@link GuavaFamily} that is instantiated on first use. A consumer that binds only an
 * {@code ImmutableList} therefore never loads the graph, multimap, range or net classes, and the
 * auto-configuration is safe on a Guava version that lacks some of them.
 *
 * <table>
 *   <caption>Intermediate shapes of {@link Kind#DELEGATE} types</caption>
 *   <tr><th>Declared type</th><th>Bound as</th></tr>
 *   <tr><td>{@code Multimap<K, V>} and its subtypes</td><td>{@code Map<K, List<V>>}</td></tr>
 *   <tr><td>{@code Table<R, C, V>} and its subtypes</td><td>{@code Map<R, Map<C, V>>}</td></tr>
 *   <tr><td>{@code Range<C>}</td><td>{@link RangeSpec}</td></tr>
 *   <tr><td>{@code RangeSet<C>} and its subtypes</td><td>{@code List<RangeSpec<C>>}</td></tr>
 *   <tr><td>{@code RangeMap<K, V>} and its subtypes</td><td>{@code List<RangeEntry<K, V>>}</td></tr>
 *   <tr><td>{@code Graph<N>}, {@code AbstractGraph<N>} and subtypes</td><td>{@code Map<N, List<N>>}</td></tr>
 *   <tr><td>{@code ValueGraph<N, V>}, {@code AbstractValueGraph<N, V>} and subtypes</td>
 *       <td>{@code Map<N, Map<N, V>>}</td></tr>
 *   <tr><td>{@code ImmutableIntArray}, {@code ImmutableLongArray}, {@code ImmutableDoubleArray}</td>
 *       <td>{@code List<Integer>}, {@code List<Long>}, {@code List<Double>}</td></tr>
 *   <tr><td>Guava {@code Optional<T>}</td><td>{@code T}</td></tr>
 * </table>
 */
final class GuavaTypes {

  /** How the binder produces a type. */
  enum Kind {
    /** Bound by Boot's collection binder as a {@code List}, then converted. */
    COLLECTION,
    /** Bound by Boot's map binder into a placeholder {@code LinkedHashMap}, then converted. */
    MAP,
    /** Not a collection or map: bound as an intermediate shape and built in {@code onSuccess}. */
    DELEGATE,
    /** Converted from a single {@code String}. */
    SCALAR
  }

  /** A group of types built by one {@link GuavaFamily}. */
  static final class Group {
    private final Kind kind;
    private final Supplier<GuavaFamily> factory;
    private volatile GuavaFamily family;

    private Group(Kind kind, Supplier<GuavaFamily> factory) {
      this.kind = kind;
      this.factory = factory;
    }

    Kind kind() {
      return kind;
    }

    /** The family, created (and its Guava classes loaded) on first call. */
    GuavaFamily family() {
      GuavaFamily result = family;
      if (result == null) {
        synchronized (this) {
          result = family;
          if (result == null) {
            result = factory.get();
            family = result;
          }
        }
      }
      return result;
    }
  }

  private static final Map<String, Group> GROUPS = new HashMap<>();

  private static final String COLLECT = "com.google.common.collect.";
  private static final String GRAPH = "com.google.common.graph.";
  private static final String PRIMITIVES = "com.google.common.primitives.";
  private static final String NET = "com.google.common.net.";

  private static void register(Kind kind, Supplier<GuavaFamily> factory, String prefix, String... names) {
    Group group = new Group(kind, factory);
    for (String name : names) {
      GROUPS.put(prefix + name, group);
    }
  }

  // The suppliers are lambdas, not constructor references: a constructor reference would resolve
  // (load) the family class while this class initializes.
  static {
    register(Kind.COLLECTION, () -> new ImmutableCollections(), COLLECT,
        "ImmutableCollection", "ImmutableList", "ImmutableSet", "ImmutableSortedSet");
    register(Kind.COLLECTION, () -> new Multisets(), COLLECT,
        "ImmutableMultiset", "ImmutableSortedMultiset", "Multiset", "SortedMultiset", "HashMultiset",
        "LinkedHashMultiset", "TreeMultiset", "ConcurrentHashMultiset", "EnumMultiset");
    register(Kind.COLLECTION, () -> new PriorityQueues(), COLLECT, "MinMaxPriorityQueue");

    register(Kind.MAP, () -> new ImmutableMaps(), COLLECT, "ImmutableMap", "ImmutableSortedMap");
    register(Kind.MAP, () -> new BiMaps(), COLLECT,
        "ImmutableBiMap", "BiMap", "HashBiMap", "EnumBiMap", "EnumHashBiMap");
    register(Kind.MAP, () -> new ClassToInstanceMaps(), COLLECT,
        "ImmutableClassToInstanceMap", "ClassToInstanceMap", "MutableClassToInstanceMap");

    register(Kind.DELEGATE, () -> new Multimaps(), COLLECT,
        "Multimap", "ListMultimap", "SetMultimap", "SortedSetMultimap", "ArrayListMultimap",
        "HashMultimap", "LinkedHashMultimap", "LinkedListMultimap", "TreeMultimap",
        "ImmutableMultimap", "ImmutableListMultimap", "ImmutableSetMultimap");
    register(Kind.DELEGATE, () -> new Tables(), COLLECT,
        "Table", "HashBasedTable", "RowSortedTable", "TreeBasedTable", "ArrayTable", "ImmutableTable");
    register(Kind.DELEGATE, () -> new Ranges(), COLLECT,
        "Range", "RangeSet", "TreeRangeSet", "ImmutableRangeSet", "RangeMap", "TreeRangeMap",
        "ImmutableRangeMap");
    register(Kind.DELEGATE, () -> new Graphs(), GRAPH,
        "Graph", "AbstractGraph", "MutableGraph", "ImmutableGraph", "ValueGraph",
        "AbstractValueGraph", "MutableValueGraph", "ImmutableValueGraph");
    register(Kind.DELEGATE, () -> new PrimitiveArrays(), PRIMITIVES,
        "ImmutableIntArray", "ImmutableLongArray", "ImmutableDoubleArray");
    register(Kind.DELEGATE, () -> new GuavaOptionals(), "com.google.common.base.", "Optional");

    register(Kind.SCALAR, () -> new NetValues(), NET,
        "HostAndPort", "HostSpecifier", "InternetDomainName", "MediaType");
    register(Kind.SCALAR, () -> new HashValues(), "com.google.common.hash.", "HashCode");
    register(Kind.SCALAR, () -> new UnsignedValues(), PRIMITIVES, "UnsignedInteger", "UnsignedLong");
  }

  /** The group of {@code type}, or {@code null} if this library does not bind it. */
  static Group group(Class<?> type) {
    return GROUPS.get(type.getName());
  }

  /** The kind of {@code type}, or {@code null} if this library does not bind it. */
  static Kind kind(Class<?> type) {
    Group group = group(type);
    return group != null ? group.kind() : null;
  }

  private GuavaTypes() {}
}
