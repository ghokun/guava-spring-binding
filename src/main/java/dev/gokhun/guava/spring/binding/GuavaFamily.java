package dev.gokhun.guava.spring.binding;

import org.springframework.core.ResolvableType;

/**
 * Builds the Guava types of one group. Implementations are the only classes that reference Guava
 * types, and each is loaded only when a type of its group is first bound; see {@link GuavaTypes}.
 */
interface GuavaFamily {

  /**
   * Builds a value of {@code type} from what the binder produced.
   *
   * @param type the declared type, always one the family was registered for
   * @param source the binder's intermediate object: a {@code List} for collections, a {@code Map}
   *     for maps, the intermediate shape for delegates, a {@code String} for scalars
   * @param declared the declared type with its generics
   */
  Object create(Class<?> type, Object source, ResolvableType declared);

  /**
   * The binder-friendly type to bind instead of {@code declared}. Only for families of
   * {@link GuavaTypes.Kind#DELEGATE} types.
   */
  default ResolvableType shape(Class<?> type, ResolvableType declared) {
    throw new UnsupportedOperationException(type.getName());
  }

  static IllegalArgumentException unsupported(Class<?> type) {
    return new IllegalArgumentException("Unsupported type " + type.getName());
  }
}
