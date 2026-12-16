package dev.gokhun.guava.spring.binding;

/**
 * Fully qualified names of the Guava types this library binds. They are string constants rather than
 * class literals so that naming a type never loads it, and the compiler copies them into the classes
 * that use them.
 */
final class GuavaNames {

  static final String IMMUTABLE_COLLECTION = "com.google.common.collect.ImmutableCollection";
  static final String IMMUTABLE_LIST = "com.google.common.collect.ImmutableList";
  static final String IMMUTABLE_SET = "com.google.common.collect.ImmutableSet";
  static final String IMMUTABLE_SORTED_SET = "com.google.common.collect.ImmutableSortedSet";
  static final String IMMUTABLE_MULTISET = "com.google.common.collect.ImmutableMultiset";
  static final String IMMUTABLE_SORTED_MULTISET = "com.google.common.collect.ImmutableSortedMultiset";
  static final String MULTISET = "com.google.common.collect.Multiset";
  static final String SORTED_MULTISET = "com.google.common.collect.SortedMultiset";
  static final String HASH_MULTISET = "com.google.common.collect.HashMultiset";
  static final String LINKED_HASH_MULTISET = "com.google.common.collect.LinkedHashMultiset";
  static final String TREE_MULTISET = "com.google.common.collect.TreeMultiset";
  static final String CONCURRENT_HASH_MULTISET = "com.google.common.collect.ConcurrentHashMultiset";
  static final String ENUM_MULTISET = "com.google.common.collect.EnumMultiset";
  static final String MIN_MAX_PRIORITY_QUEUE = "com.google.common.collect.MinMaxPriorityQueue";
  static final String IMMUTABLE_MAP = "com.google.common.collect.ImmutableMap";
  static final String IMMUTABLE_SORTED_MAP = "com.google.common.collect.ImmutableSortedMap";
  static final String IMMUTABLE_BI_MAP = "com.google.common.collect.ImmutableBiMap";
  static final String BI_MAP = "com.google.common.collect.BiMap";
  static final String HASH_BI_MAP = "com.google.common.collect.HashBiMap";
  static final String ENUM_BI_MAP = "com.google.common.collect.EnumBiMap";
  static final String ENUM_HASH_BI_MAP = "com.google.common.collect.EnumHashBiMap";
  static final String IMMUTABLE_CLASS_TO_INSTANCE_MAP = "com.google.common.collect.ImmutableClassToInstanceMap";
  static final String CLASS_TO_INSTANCE_MAP = "com.google.common.collect.ClassToInstanceMap";
  static final String MUTABLE_CLASS_TO_INSTANCE_MAP = "com.google.common.collect.MutableClassToInstanceMap";
  static final String MULTIMAP = "com.google.common.collect.Multimap";
  static final String LIST_MULTIMAP = "com.google.common.collect.ListMultimap";
  static final String SET_MULTIMAP = "com.google.common.collect.SetMultimap";
  static final String SORTED_SET_MULTIMAP = "com.google.common.collect.SortedSetMultimap";
  static final String ARRAY_LIST_MULTIMAP = "com.google.common.collect.ArrayListMultimap";
  static final String HASH_MULTIMAP = "com.google.common.collect.HashMultimap";
  static final String LINKED_HASH_MULTIMAP = "com.google.common.collect.LinkedHashMultimap";
  static final String LINKED_LIST_MULTIMAP = "com.google.common.collect.LinkedListMultimap";
  static final String TREE_MULTIMAP = "com.google.common.collect.TreeMultimap";
  static final String IMMUTABLE_MULTIMAP = "com.google.common.collect.ImmutableMultimap";
  static final String IMMUTABLE_LIST_MULTIMAP = "com.google.common.collect.ImmutableListMultimap";
  static final String IMMUTABLE_SET_MULTIMAP = "com.google.common.collect.ImmutableSetMultimap";
  static final String TABLE = "com.google.common.collect.Table";
  static final String HASH_BASED_TABLE = "com.google.common.collect.HashBasedTable";
  static final String ROW_SORTED_TABLE = "com.google.common.collect.RowSortedTable";
  static final String TREE_BASED_TABLE = "com.google.common.collect.TreeBasedTable";
  static final String ARRAY_TABLE = "com.google.common.collect.ArrayTable";
  static final String IMMUTABLE_TABLE = "com.google.common.collect.ImmutableTable";
  static final String RANGE = "com.google.common.collect.Range";
  static final String RANGE_SET = "com.google.common.collect.RangeSet";
  static final String TREE_RANGE_SET = "com.google.common.collect.TreeRangeSet";
  static final String IMMUTABLE_RANGE_SET = "com.google.common.collect.ImmutableRangeSet";
  static final String RANGE_MAP = "com.google.common.collect.RangeMap";
  static final String TREE_RANGE_MAP = "com.google.common.collect.TreeRangeMap";
  static final String IMMUTABLE_RANGE_MAP = "com.google.common.collect.ImmutableRangeMap";
  static final String GRAPH = "com.google.common.graph.Graph";
  static final String ABSTRACT_GRAPH = "com.google.common.graph.AbstractGraph";
  static final String MUTABLE_GRAPH = "com.google.common.graph.MutableGraph";
  static final String IMMUTABLE_GRAPH = "com.google.common.graph.ImmutableGraph";
  static final String VALUE_GRAPH = "com.google.common.graph.ValueGraph";
  static final String ABSTRACT_VALUE_GRAPH = "com.google.common.graph.AbstractValueGraph";
  static final String MUTABLE_VALUE_GRAPH = "com.google.common.graph.MutableValueGraph";
  static final String IMMUTABLE_VALUE_GRAPH = "com.google.common.graph.ImmutableValueGraph";
  static final String IMMUTABLE_INT_ARRAY = "com.google.common.primitives.ImmutableIntArray";
  static final String IMMUTABLE_LONG_ARRAY = "com.google.common.primitives.ImmutableLongArray";
  static final String IMMUTABLE_DOUBLE_ARRAY = "com.google.common.primitives.ImmutableDoubleArray";
  static final String OPTIONAL = "com.google.common.base.Optional";
  static final String HOST_AND_PORT = "com.google.common.net.HostAndPort";
  static final String HOST_SPECIFIER = "com.google.common.net.HostSpecifier";
  static final String INTERNET_DOMAIN_NAME = "com.google.common.net.InternetDomainName";
  static final String MEDIA_TYPE = "com.google.common.net.MediaType";
  static final String HASH_CODE = "com.google.common.hash.HashCode";
  static final String UNSIGNED_INTEGER = "com.google.common.primitives.UnsignedInteger";
  static final String UNSIGNED_LONG = "com.google.common.primitives.UnsignedLong";

  private GuavaNames() {}
}
