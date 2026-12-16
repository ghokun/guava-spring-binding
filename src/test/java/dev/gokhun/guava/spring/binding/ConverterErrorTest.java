package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSortedMap;
import com.google.common.collect.ImmutableSortedSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;
import org.springframework.core.convert.TypeDescriptor;

/**
 * Failures inside {@code copyOf} must say what was being built and from what. Spring Boot adds the
 * property name ("Failed to bind properties under 'x'") around whatever these throw.
 *
 * <p>Null values and non-comparable elements cannot come out of Boot's binder (a property is never
 * bound to null, and every bindable scalar is comparable), so they are exercised on the converters
 * directly.
 */
class ConverterErrorTest {

  private static TypeDescriptor type(Class<?> raw, Class<?>... generics) {
    return new TypeDescriptor(ResolvableType.forClassWithGenerics(raw, generics), null, null);
  }

  @Test
  void nullMapValueNamesTheTypeAndTheOffendingEntries() {
    Map<String, String> source = new LinkedHashMap<>();
    source.put("a", null);
    assertThatThrownBy(
            () ->
                new GuavaMapConverter()
                    .convert(
                        source,
                        TypeDescriptor.valueOf(Map.class),
                        type(ImmutableMap.class, String.class, String.class)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Cannot create ImmutableMap from {a=null}")
        .hasMessageContaining("null");
  }

  @Test
  void nonComparableSortedSetElementsNameTheType() {
    assertThatThrownBy(
            () ->
                new GuavaCollectionConverter()
                    .convert(
                        List.of(new Object(), new Object()),
                        TypeDescriptor.valueOf(List.class),
                        type(ImmutableSortedSet.class, Object.class)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Cannot create ImmutableSortedSet");
  }

  @Test
  void nonComparableSortedMapKeysNameTheType() {
    assertThatThrownBy(
            () ->
                new GuavaMapConverter()
                    .convert(
                        Map.of(new Object(), "x", new Object(), "y"),
                        TypeDescriptor.valueOf(Map.class),
                        type(ImmutableSortedMap.class, Object.class, String.class)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Cannot create ImmutableSortedMap");
  }

  @Test
  void exactTypeMatchingOnly() {
    GuavaMapConverter converter = new GuavaMapConverter();
    assertThat(converter.matches(TypeDescriptor.valueOf(Map.class), TypeDescriptor.valueOf(ImmutableMap.class)))
        .isTrue();
    assertThat(converter.matches(TypeDescriptor.valueOf(Map.class), TypeDescriptor.valueOf(Map.class)))
        .isFalse();
  }
}
