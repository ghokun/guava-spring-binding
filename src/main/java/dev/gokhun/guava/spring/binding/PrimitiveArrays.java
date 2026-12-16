package dev.gokhun.guava.spring.binding;

import com.google.common.primitives.ImmutableDoubleArray;
import com.google.common.primitives.ImmutableIntArray;
import com.google.common.primitives.ImmutableLongArray;
import java.util.Collection;
import org.springframework.core.ResolvableType;

/** Immutable primitive arrays, bound as a list of the boxed element type. */
final class PrimitiveArrays implements GuavaFamily {

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    return Shapes.list(
        ResolvableType.forClass(
            switch (type.getName()) {
              case GuavaNames.IMMUTABLE_INT_ARRAY -> Integer.class;
              case GuavaNames.IMMUTABLE_LONG_ARRAY -> Long.class;
              default -> Double.class;
            }));
  }

  @Override
  @SuppressWarnings("unchecked")
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    return switch (type.getName()) {
      case GuavaNames.IMMUTABLE_INT_ARRAY -> ImmutableIntArray.copyOf((Collection<Integer>) source);
      case GuavaNames.IMMUTABLE_LONG_ARRAY -> ImmutableLongArray.copyOf((Collection<Long>) source);
      case GuavaNames.IMMUTABLE_DOUBLE_ARRAY -> ImmutableDoubleArray.copyOf((Collection<Double>) source);
      default -> throw GuavaFamily.unsupported(type);
    };
  }
}
