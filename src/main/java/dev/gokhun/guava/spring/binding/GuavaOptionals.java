package dev.gokhun.guava.spring.binding;

import com.google.common.base.Optional;
import org.springframework.core.ResolvableType;

/** Guava's {@code Optional}, bound as its content. */
final class GuavaOptionals implements GuavaFamily {

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    return Shapes.generic(declared, Optional.class, 0);
  }

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    return Optional.of(source);
  }
}
