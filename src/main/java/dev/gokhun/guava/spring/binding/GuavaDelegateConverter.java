package dev.gokhun.guava.spring.binding;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Pass-through converter for values built by {@link GuavaBindHandler}.
 *
 * <p>After {@code onSuccess} the binder converts the (already real) Guava value to the target it
 * was bound with, which is the intermediate type carrying a {@link GuavaDelegate} marker. This
 * converter accepts exactly that case and returns the value unchanged. It never matches targets
 * without the marker, nor sources that are not an instance of the marked declared type.
 *
 * <p>The intermediate types are {@code List}, {@code Map}, {@link RangeSpec} or, for Guava's
 * {@code Optional}, anything, so the converter is registered for {@code (Object, List)},
 * {@code (Object, Map)} and {@code (Object, Object)}. These sort ahead of Spring's own converters
 * for the same targets, and a {@code (Collection, Collection)} converter cannot interfere because
 * the delegate types are neither collections nor maps.
 */
final class GuavaDelegateConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    return Set.of(
        new ConvertiblePair(Object.class, List.class),
        new ConvertiblePair(Object.class, Map.class),
        new ConvertiblePair(Object.class, Object.class));
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    GuavaDelegate marker = targetType.getAnnotation(GuavaDelegate.class);
    return marker != null && marker.value().isAssignableFrom(sourceType.getType());
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    return source;
  }
}
