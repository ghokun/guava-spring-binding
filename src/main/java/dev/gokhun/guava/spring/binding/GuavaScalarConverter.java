package dev.gokhun.guava.spring.binding;

import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts a single {@code String} property value to a Guava value type: {@code HostAndPort},
 * {@code HostSpecifier}, {@code InternetDomainName}, {@code MediaType}, {@code HashCode},
 * {@code UnsignedInteger} and {@code UnsignedLong}. An empty value converts to {@code null}, and a
 * value that cannot be parsed fails with a message naming the input and the target type.
 *
 * <p>Registered for {@code (String, Object)} and, because Spring's number converter claims every
 * {@code Number} target, {@code (String, Number)}; matches by class name, see
 * {@link GuavaCollectionConverter}.
 */
final class GuavaScalarConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    return Set.of(
        new ConvertiblePair(String.class, Object.class), new ConvertiblePair(String.class, Number.class));
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return GuavaTypes.kind(targetType.getType()) == GuavaTypes.Kind.SCALAR;
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    String text = ((String) source).trim();
    if (text.isEmpty()) {
      return null;
    }
    Class<?> type = targetType.getType();
    try {
      return GuavaTypes.group(type).family().create(type, text, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot parse '" + text + "' as " + type.getSimpleName() + ": " + ex.getMessage(), ex);
    }
  }
}
