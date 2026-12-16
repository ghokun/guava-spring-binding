package dev.gokhun.guava.spring.binding;

import com.google.common.collect.BoundType;
import com.google.common.collect.Range;

/**
 * Binder-friendly shape of a Guava {@link Range}: {@code lower}/{@code upper} endpoints (absent
 * means unbounded) and their bound types (default {@code CLOSED}).
 */
record RangeSpec<C extends Comparable<?>>(
    C lower, C upper, BoundType lowerBoundType, BoundType upperBoundType) {

  @SuppressWarnings({"unchecked", "rawtypes"})
  Range<C> toRange() {
    BoundType lowerType = lowerBoundType != null ? lowerBoundType : BoundType.CLOSED;
    BoundType upperType = upperBoundType != null ? upperBoundType : BoundType.CLOSED;
    Range range;
    if (lower == null && upper == null) {
      range = Range.all();
    } else if (upper == null) {
      range = Range.downTo(lower, lowerType);
    } else if (lower == null) {
      range = Range.upTo(upper, upperType);
    } else {
      range = Range.range(lower, lowerType, upper, upperType);
    }
    return range;
  }
}
