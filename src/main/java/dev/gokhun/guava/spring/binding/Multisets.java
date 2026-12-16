package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ConcurrentHashMultiset;
import com.google.common.collect.EnumMultiset;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.ImmutableMultiset;
import com.google.common.collect.ImmutableSortedMultiset;
import com.google.common.collect.LinkedHashMultiset;
import com.google.common.collect.TreeMultiset;
import java.util.Collection;
import org.springframework.core.ResolvableType;

/** Immutable and mutable multisets. The interfaces {@code Multiset} and {@code SortedMultiset} are
 * built as {@code LinkedHashMultiset} and {@code TreeMultiset}. */
final class Multisets implements GuavaFamily {

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Collection<?> elements = (Collection<?>) source;
    switch (type.getName()) {
      case GuavaNames.IMMUTABLE_MULTISET:
        return ImmutableMultiset.copyOf(elements);
      case GuavaNames.IMMUTABLE_SORTED_MULTISET:
        return ImmutableSortedMultiset.copyOf(Shapes.comparable(elements));
      case GuavaNames.MULTISET:
      case GuavaNames.LINKED_HASH_MULTISET:
        return LinkedHashMultiset.create(elements);
      case GuavaNames.HASH_MULTISET:
        return HashMultiset.create(elements);
      case GuavaNames.CONCURRENT_HASH_MULTISET:
        return ConcurrentHashMultiset.create(elements);
      case GuavaNames.SORTED_MULTISET:
      case GuavaNames.TREE_MULTISET:
        return TreeMultiset.create(Shapes.comparable(elements));
      case GuavaNames.ENUM_MULTISET:
        Class<?> element = declared.as(Collection.class).getGeneric(0).resolve();
        if (element == null || !element.isEnum()) {
          throw new IllegalArgumentException("Element type of " + declared + " must be an enum");
        }
        EnumMultiset result = EnumMultiset.create((Class) element);
        result.addAll(elements);
        return result;
      default:
        throw GuavaFamily.unsupported(type);
    }
  }
}
