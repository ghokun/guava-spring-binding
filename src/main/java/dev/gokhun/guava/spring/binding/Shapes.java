package dev.gokhun.guava.spring.binding;

import java.util.List;
import java.util.Map;
import org.springframework.core.ResolvableType;

/** Helpers for composing intermediate shapes. Uses only JDK and Spring types. */
final class Shapes {

  /**
   * Returns generic {@code index} of {@code type} viewed as {@code as}, as a detached type.
   *
   * <p>Detaching matters: {@code ResolvableType.forClassWithGenerics} resolves type variables by
   * <em>name</em>, so a generic that is still a variable (say a class's own {@code V}) would be
   * captured by the {@code V} of the {@code Map} it is nested in.
   */
  static ResolvableType generic(ResolvableType type, Class<?> as, int index) {
    return detach(type.as(as).getGeneric(index));
  }

  static ResolvableType detach(ResolvableType type) {
    Class<?> raw = type.resolve(Object.class);
    ResolvableType[] generics = type.getGenerics();
    if (generics.length == 0) {
      return ResolvableType.forClass(raw);
    }
    ResolvableType[] detached = new ResolvableType[generics.length];
    for (int i = 0; i < generics.length; i++) {
      detached[i] = detach(generics[i]);
    }
    return ResolvableType.forClassWithGenerics(raw, detached);
  }

  static ResolvableType list(ResolvableType element) {
    return ResolvableType.forClassWithGenerics(List.class, element);
  }

  static ResolvableType map(ResolvableType key, ResolvableType value) {
    return ResolvableType.forClassWithGenerics(Map.class, key, value);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  static <T extends Comparable> Iterable<T> comparable(Iterable<?> source) {
    return (Iterable<T>) source;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  static Map rawMap(Map<?, ?> source) {
    return source;
  }

  private Shapes() {}
}
