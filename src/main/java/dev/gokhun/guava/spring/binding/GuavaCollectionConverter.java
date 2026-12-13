package dev.gokhun.guava.spring.binding;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts the {@code List} that Spring Boot's collection binder produces into the declared Guava
 * collection type, and passes a value that already is of the declared type through unchanged
 * (Boot converts the bound value to the declared type a second time).
 *
 * <p>The converter is registered for the JDK pairs {@code (Collection, Collection)},
 * {@code (Object[], Collection)} and {@code (String, Collection)}, the same pairs Spring's own
 * collection converters use. Spring consults the most recently registered converter of a pair
 * first, and {@link #matches} accepts only the Guava collection types of {@link GuavaTypes}, decided
 * by class name. No Guava class is therefore loaded until one of them is actually bound.
 *
 * <p>The array and string pairs are for {@code @DefaultValue({"a", "b"})} on record parameters,
 * which Boot converts straight from the annotation's {@code String[]} to the declared type.
 */
final class GuavaCollectionConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    return Set.of(
        new ConvertiblePair(Collection.class, Collection.class),
        new ConvertiblePair(Object[].class, Collection.class),
        new ConvertiblePair(String.class, Collection.class));
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return GuavaTypes.kind(targetType.getType()) == GuavaTypes.Kind.COLLECTION;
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
      Collection<?> elements =
          (source instanceof Collection<?> collection) ? collection : toList(source, sourceType, targetType);
      return GuavaTypes.group(type).family().create(type, elements, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot create " + type.getSimpleName() + " from " + source + ": " + ex.getMessage(), ex);
    }
  }

  /** Splits a String / array into a List with elements converted to the declared element type. */
  private static Collection<?> toList(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    TypeDescriptor list = TypeDescriptor.collection(List.class, targetType.getElementTypeDescriptor());
    return (Collection<?>) ApplicationConversionService.getSharedInstance().convert(source, sourceType, list);
  }
}
