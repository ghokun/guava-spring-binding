package dev.gokhun.guava.spring.binding;

import com.google.common.collect.MinMaxPriorityQueue;
import java.util.Collection;
import org.springframework.core.ResolvableType;

/** {@code MinMaxPriorityQueue}, ordered naturally. */
final class PriorityQueues implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    return MinMaxPriorityQueue.create(Shapes.comparable((Collection<?>) source));
  }
}
