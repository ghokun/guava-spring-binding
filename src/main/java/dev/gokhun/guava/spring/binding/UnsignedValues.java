package dev.gokhun.guava.spring.binding;

import com.google.common.primitives.UnsignedInteger;
import com.google.common.primitives.UnsignedLong;
import org.springframework.core.ResolvableType;

/** {@code UnsignedInteger} and {@code UnsignedLong}. */
final class UnsignedValues implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    String text = (String) source;
    return type.getName().equals(GuavaNames.UNSIGNED_INTEGER)
        ? UnsignedInteger.valueOf(text)
        : UnsignedLong.valueOf(text);
  }
}
