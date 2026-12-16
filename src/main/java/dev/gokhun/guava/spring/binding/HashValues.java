package dev.gokhun.guava.spring.binding;

import com.google.common.hash.HashCode;
import org.springframework.core.ResolvableType;

/** {@code HashCode}, from its hexadecimal string. */
final class HashValues implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    return HashCode.fromString((String) source);
  }
}
