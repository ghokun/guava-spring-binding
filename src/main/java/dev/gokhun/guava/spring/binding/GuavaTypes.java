package dev.gokhun.guava.spring.binding;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registry of the Guava types this library binds, keyed by <em>class name</em>
 * (see {@link GuavaNames}).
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

  private static void register(Kind kind, Supplier<GuavaFamily> factory, String... names) {
    Group group = new Group(kind, factory);
    for (String name : names) {
      GROUPS.put(name, group);
    }
  }

  // The suppliers are lambdas, not constructor references: a constructor reference would resolve
  // (load) the family class while this class initializes.
  static {
    register(Kind.COLLECTION, () -> new ImmutableCollections(),
        GuavaNames.IMMUTABLE_COLLECTION, GuavaNames.IMMUTABLE_LIST, GuavaNames.IMMUTABLE_SET,
        GuavaNames.IMMUTABLE_SORTED_SET);
    register(Kind.COLLECTION, () -> new Multisets(),
        GuavaNames.IMMUTABLE_MULTISET, GuavaNames.IMMUTABLE_SORTED_MULTISET, GuavaNames.MULTISET,
        GuavaNames.SORTED_MULTISET, GuavaNames.HASH_MULTISET, GuavaNames.LINKED_HASH_MULTISET,
        GuavaNames.TREE_MULTISET, GuavaNames.CONCURRENT_HASH_MULTISET, GuavaNames.ENUM_MULTISET);
    register(Kind.COLLECTION, () -> new PriorityQueues(),
        GuavaNames.MIN_MAX_PRIORITY_QUEUE);

    register(Kind.MAP, () -> new ImmutableMaps(),
        GuavaNames.IMMUTABLE_MAP, GuavaNames.IMMUTABLE_SORTED_MAP);
    register(Kind.MAP, () -> new BiMaps(),
        GuavaNames.IMMUTABLE_BI_MAP, GuavaNames.BI_MAP, GuavaNames.HASH_BI_MAP,
        GuavaNames.ENUM_BI_MAP, GuavaNames.ENUM_HASH_BI_MAP);
    register(Kind.MAP, () -> new ClassToInstanceMaps(),
        GuavaNames.IMMUTABLE_CLASS_TO_INSTANCE_MAP, GuavaNames.CLASS_TO_INSTANCE_MAP,
        GuavaNames.MUTABLE_CLASS_TO_INSTANCE_MAP);

    register(Kind.DELEGATE, () -> new Multimaps(),
        GuavaNames.MULTIMAP, GuavaNames.LIST_MULTIMAP, GuavaNames.SET_MULTIMAP,
        GuavaNames.SORTED_SET_MULTIMAP, GuavaNames.ARRAY_LIST_MULTIMAP, GuavaNames.HASH_MULTIMAP,
        GuavaNames.LINKED_HASH_MULTIMAP, GuavaNames.LINKED_LIST_MULTIMAP, GuavaNames.TREE_MULTIMAP,
        GuavaNames.IMMUTABLE_MULTIMAP, GuavaNames.IMMUTABLE_LIST_MULTIMAP,
        GuavaNames.IMMUTABLE_SET_MULTIMAP);
    register(Kind.DELEGATE, () -> new Tables(),
        GuavaNames.TABLE, GuavaNames.HASH_BASED_TABLE, GuavaNames.ROW_SORTED_TABLE,
        GuavaNames.TREE_BASED_TABLE, GuavaNames.ARRAY_TABLE, GuavaNames.IMMUTABLE_TABLE);
    register(Kind.DELEGATE, () -> new Ranges(),
        GuavaNames.RANGE, GuavaNames.RANGE_SET, GuavaNames.TREE_RANGE_SET,
        GuavaNames.IMMUTABLE_RANGE_SET, GuavaNames.RANGE_MAP, GuavaNames.TREE_RANGE_MAP,
        GuavaNames.IMMUTABLE_RANGE_MAP);
    register(Kind.DELEGATE, () -> new Graphs(),
        GuavaNames.GRAPH, GuavaNames.ABSTRACT_GRAPH, GuavaNames.MUTABLE_GRAPH,
        GuavaNames.IMMUTABLE_GRAPH, GuavaNames.VALUE_GRAPH, GuavaNames.ABSTRACT_VALUE_GRAPH,
        GuavaNames.MUTABLE_VALUE_GRAPH, GuavaNames.IMMUTABLE_VALUE_GRAPH);
    register(Kind.DELEGATE, () -> new PrimitiveArrays(),
        GuavaNames.IMMUTABLE_INT_ARRAY, GuavaNames.IMMUTABLE_LONG_ARRAY,
        GuavaNames.IMMUTABLE_DOUBLE_ARRAY);
    register(Kind.DELEGATE, () -> new GuavaOptionals(),
        GuavaNames.OPTIONAL);

    register(Kind.SCALAR, () -> new NetValues(),
        GuavaNames.HOST_AND_PORT, GuavaNames.HOST_SPECIFIER, GuavaNames.INTERNET_DOMAIN_NAME,
        GuavaNames.MEDIA_TYPE);
    register(Kind.SCALAR, () -> new HashValues(),
        GuavaNames.HASH_CODE);
    register(Kind.SCALAR, () -> new UnsignedValues(),
        GuavaNames.UNSIGNED_INTEGER, GuavaNames.UNSIGNED_LONG);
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
