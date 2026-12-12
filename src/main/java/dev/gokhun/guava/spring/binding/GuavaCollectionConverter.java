package dev.gokhun.guava.spring.binding;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts the {@code List} that Spring Boot's collection binder produces into the declared Guava
 * collection type.
 *
 * <p>Matches the <em>exact</em> declared type. Spring looks converters up through the target's class
 * hierarchy, so without the exact check the converter registered for {@code ImmutableSet} would
 * also be offered for subtype targets that have no converter of their own.
 */
final class GuavaCollectionConverter implements ConditionalGenericConverter {

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    Set<ConvertiblePair> pairs = new LinkedHashSet<>();
    for (Class<?> type : GuavaTypes.COLLECTIONS.keySet()) {
      pairs.add(new ConvertiblePair(Collection.class, type));
      // Used for @DefaultValue("a,b") on constructor-bound parameters, which Spring Boot converts
      // from the annotation's String[] (or its single String) straight to the declared type.
      pairs.add(new ConvertiblePair(Object[].class, type));
      pairs.add(new ConvertiblePair(String.class, type));
    }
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
      Collection<?> elements = (source instanceof Collection<?> c) ? c : toList(source, sourceType, targetType);
      return GuavaTypes.COLLECTIONS.get(type).create(elements, targetType.getResolvableType());
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot create " + type.getSimpleName() + " from " + source + ": " + ex.getMessage(), ex);
    }
  }

  /** Splits a String / array into a List with elements converted to the declared element type. */
  @SuppressWarnings("unchecked")
  private static Collection<?> toList(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    TypeDescriptor list = TypeDescriptor.collection(List.class, targetType.getElementTypeDescriptor());
    return (Collection<?>) DelegateConversion.SERVICE.convert(source, sourceType, list);
  }

  /** Lazily holds Spring Boot's shared conversion service (String splitting, Duration, ...). */
  private static final class DelegateConversion {
    static final ConversionService SERVICE = ApplicationConversionService.getSharedInstance();
  }
}
