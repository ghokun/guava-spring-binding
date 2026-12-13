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
    return switch (type.getSimpleName()) {
      case "ImmutableCollection", "ImmutableList" -> ImmutableList.copyOf(elements);
      case "ImmutableSet" -> ImmutableSet.copyOf(elements);
      case "ImmutableSortedSet" -> ImmutableSortedSet.copyOf(Shapes.comparable(elements));
      default -> throw GuavaFamily.unsupported(type);
    };
  }
}
