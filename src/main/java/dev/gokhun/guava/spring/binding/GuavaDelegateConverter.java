package dev.gokhun.guava.spring.binding;

import java.util.LinkedHashSet;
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
 */
final class GuavaDelegateConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    // Registered per real type, not as (Object, Object): Spring searches the source's class
    // hierarchy first, so (X, Object) beats built-ins such as ObjectToCollectionConverter, which
    // would otherwise wrap the built value in a singleton list.
    Set<ConvertiblePair> pairs = new LinkedHashSet<>();
    GuavaDelegates.DELEGATES.keySet().forEach(t -> pairs.add(new ConvertiblePair(t, Object.class)));
    return pairs;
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
