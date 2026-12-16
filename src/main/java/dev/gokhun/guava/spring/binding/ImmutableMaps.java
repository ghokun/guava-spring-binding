package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSortedMap;
import java.util.Map;
import org.springframework.core.ResolvableType;

/** {@code ImmutableMap} and {@code ImmutableSortedMap}. */
final class ImmutableMaps implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Map<?, ?> entries = (Map<?, ?>) source;
    return switch (type.getName()) {
      case GuavaNames.IMMUTABLE_MAP -> ImmutableMap.copyOf(entries);
      case GuavaNames.IMMUTABLE_SORTED_MAP -> ImmutableSortedMap.copyOf(Shapes.rawMap(entries));
      default -> throw GuavaFamily.unsupported(type);
    };
  }
}
