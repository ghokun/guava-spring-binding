package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.TreeMultimap;
import java.util.Collection;
import java.util.Map;
import org.springframework.core.ResolvableType;

/**
 * Multimaps, bound as {@code Map<K, List<V>>}. The interfaces are built as {@code Multimap} and
 * {@code ListMultimap}: {@code ArrayListMultimap}, {@code SetMultimap}: {@code LinkedHashMultimap},
 * {@code SortedSetMultimap}: {@code TreeMultimap}, {@code ImmutableMultimap}:
 * {@code ImmutableListMultimap}.
 */
final class Multimaps implements GuavaFamily {

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    return Shapes.map(
        Shapes.generic(declared, Multimap.class, 0), Shapes.list(Shapes.generic(declared, Multimap.class, 1)));
  }

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Map<Object, Collection<Object>> entries = (Map<Object, Collection<Object>>) source;
    switch (type.getName()) {
      case GuavaNames.MULTIMAP:
      case GuavaNames.LIST_MULTIMAP:
      case GuavaNames.ARRAY_LIST_MULTIMAP:
        return fill(ArrayListMultimap.create(), entries);
      case GuavaNames.SET_MULTIMAP:
      case GuavaNames.LINKED_HASH_MULTIMAP:
        return fill(LinkedHashMultimap.create(), entries);
      case GuavaNames.SORTED_SET_MULTIMAP:
      case GuavaNames.TREE_MULTIMAP:
        return fill((Multimap) TreeMultimap.create(), entries);
      case GuavaNames.HASH_MULTIMAP:
        return fill(HashMultimap.create(), entries);
      case GuavaNames.LINKED_LIST_MULTIMAP:
        return fill(LinkedListMultimap.create(), entries);
      case GuavaNames.IMMUTABLE_MULTIMAP:
      case GuavaNames.IMMUTABLE_LIST_MULTIMAP:
        return immutable(ImmutableListMultimap.builder(), entries);
      case GuavaNames.IMMUTABLE_SET_MULTIMAP:
        return immutable(ImmutableSetMultimap.builder(), entries);
      default:
        throw GuavaFamily.unsupported(type);
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Multimap fill(Multimap target, Map<Object, Collection<Object>> entries) {
    entries.forEach((k, vs) -> target.putAll(k, vs));
    return target;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ImmutableMultimap<?, ?> immutable(
      ImmutableMultimap.Builder builder, Map<Object, Collection<Object>> entries) {
    entries.forEach(builder::putAll);
    return builder.build();
  }
}
