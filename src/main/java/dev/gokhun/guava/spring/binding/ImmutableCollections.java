package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedSet;
import java.util.Collection;
import org.springframework.core.ResolvableType;

/** {@code ImmutableCollection}, {@code ImmutableList}, {@code ImmutableSet}, {@code ImmutableSortedSet}. */
final class ImmutableCollections implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Collection<?> elements = (Collection<?>) source;
    return switch (type.getName()) {
      case GuavaNames.IMMUTABLE_COLLECTION, GuavaNames.IMMUTABLE_LIST -> ImmutableList.copyOf(elements);
      case GuavaNames.IMMUTABLE_SET -> ImmutableSet.copyOf(elements);
      case GuavaNames.IMMUTABLE_SORTED_SET -> ImmutableSortedSet.copyOf(Shapes.comparable(elements));
      default -> throw GuavaFamily.unsupported(type);
    };
  }
}
