package io.github.ghokun.guava.spring.binding;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts the {@code List} that Spring Boot's collection binder produces into the declared Guava
 * collection type.
 *
 * <p>Matches the <em>exact</em> declared type: Spring's conversion service would otherwise offer a
 * converter for {@code ImmutableSet} to an {@code ImmutableSortedSet} target and silently return the
 * wrong type.
 */
final class GuavaCollectionConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    Set<ConvertiblePair> pairs = new LinkedHashSet<>();
    GuavaTypes.COLLECTIONS.keySet().forEach(t -> pairs.add(new ConvertiblePair(Collection.class, t)));
    return pairs;
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return GuavaTypes.COLLECTIONS.containsKey(targetType.getType());
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    Class<?> type = targetType.getType();
    try {
      return GuavaTypes.COLLECTIONS.get(type).create((Collection<?>) source, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot create " + type.getSimpleName() + " from " + source + ": " + ex.getMessage(), ex);
    }
  }
}
