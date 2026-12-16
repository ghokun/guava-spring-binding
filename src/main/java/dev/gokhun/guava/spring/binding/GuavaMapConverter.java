package dev.gokhun.guava.spring.binding;

import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts the {@code LinkedHashMap} supplied by {@link GuavaBindHandler} into the declared Guava
 * map type, and passes a value that already is of the declared type through unchanged.
 *
 * <p>Registered for the JDK pair {@code (Map, Map)} and matching by class name, for the reasons
 * given at {@link GuavaCollectionConverter}.
 */
final class GuavaMapConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    return Set.of(new ConvertiblePair(Map.class, Map.class));
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return GuavaTypes.kind(targetType.getType()) == GuavaTypes.Kind.MAP;
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    Class<?> type = targetType.getType();
    if (type.isInstance(source)) {
      return source;
    }
    try {
      return GuavaTypes.group(type).family().create(type, source, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot create " + type.getSimpleName() + " from " + source + ": " + ex.getMessage(), ex);
    }
  }
}
