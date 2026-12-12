package io.github.ghokun.guava.spring.binding;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts the {@code LinkedHashMap} supplied by {@link GuavaMapBindHandler} into the declared
 * Guava map type. Matches the exact declared type, see {@link GuavaCollectionConverter}.
 */
final class GuavaMapConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    Set<ConvertiblePair> pairs = new LinkedHashSet<>();
    GuavaTypes.MAPS.keySet().forEach(t -> pairs.add(new ConvertiblePair(Map.class, t)));
    return pairs;
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return GuavaTypes.MAPS.containsKey(targetType.getType());
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    Class<?> type = targetType.getType();
    try {
      return GuavaTypes.MAPS.get(type).create((Map<?, ?>) source, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot create " + type.getSimpleName() + " from " + source + ": " + ex.getMessage(), ex);
    }
  }
}
