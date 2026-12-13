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
            switch (type.getSimpleName()) {
              case "ImmutableIntArray" -> Integer.class;
              case "ImmutableLongArray" -> Long.class;
              default -> Double.class;
            }));
  }

  @Override
  @SuppressWarnings("unchecked")
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    return switch (type.getSimpleName()) {
      case "ImmutableIntArray" -> ImmutableIntArray.copyOf((Collection<Integer>) source);
      case "ImmutableLongArray" -> ImmutableLongArray.copyOf((Collection<Long>) source);
      case "ImmutableDoubleArray" -> ImmutableDoubleArray.copyOf((Collection<Double>) source);
      default -> throw GuavaFamily.unsupported(type);
    };
  }
}
