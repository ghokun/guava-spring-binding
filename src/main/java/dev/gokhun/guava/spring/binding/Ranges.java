package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ImmutableRangeMap;
import com.google.common.collect.ImmutableRangeSet;
import com.google.common.collect.Range;
import com.google.common.collect.RangeMap;
import com.google.common.collect.RangeSet;
import com.google.common.collect.TreeRangeMap;
import com.google.common.collect.TreeRangeSet;
import java.util.List;
import org.springframework.core.ResolvableType;

/**
 * Ranges. A {@code Range} is bound as a {@link RangeSpec}, a {@code RangeSet} as a list of them and a
 * {@code RangeMap} as a list of {@link RangeEntry}. {@code RangeSet} is built as a
 * {@code TreeRangeSet}, {@code RangeMap} as a {@code TreeRangeMap}.
 */
final class Ranges implements GuavaFamily {

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    return switch (type.getName()) {
      case GuavaNames.RANGE -> spec(Shapes.generic(declared, Range.class, 0));
      case GuavaNames.RANGE_SET, GuavaNames.TREE_RANGE_SET, GuavaNames.IMMUTABLE_RANGE_SET ->
          Shapes.list(spec(Shapes.generic(declared, RangeSet.class, 0)));
      default ->
          Shapes.list(
              ResolvableType.forClassWithGenerics(
                  RangeEntry.class,
                  Shapes.generic(declared, RangeMap.class, 0),
                  Shapes.generic(declared, RangeMap.class, 1)));
    };
  }

  private static ResolvableType spec(ResolvableType endpoint) {
    return ResolvableType.forClassWithGenerics(RangeSpec.class, endpoint);
  }

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    switch (type.getName()) {
      case GuavaNames.RANGE:
        return ((RangeSpec<?>) source).toRange();
      case GuavaNames.RANGE_SET:
      case GuavaNames.TREE_RANGE_SET:
        TreeRangeSet set = TreeRangeSet.create();
        ((List<RangeSpec>) source).forEach(spec -> set.add(spec.toRange()));
        return set;
      case GuavaNames.IMMUTABLE_RANGE_SET:
        ImmutableRangeSet.Builder setBuilder = ImmutableRangeSet.builder();
        ((List<RangeSpec>) source).forEach(spec -> setBuilder.add(spec.toRange()));
        return setBuilder.build();
      case GuavaNames.RANGE_MAP:
      case GuavaNames.TREE_RANGE_MAP:
        TreeRangeMap map = TreeRangeMap.create();
        ((List<RangeEntry>) source).forEach(e -> map.put(e.range().toRange(), e.value()));
        return map;
      case GuavaNames.IMMUTABLE_RANGE_MAP:
        ImmutableRangeMap.Builder mapBuilder = ImmutableRangeMap.builder();
        ((List<RangeEntry>) source).forEach(e -> mapBuilder.put(e.range().toRange(), e.value()));
        return mapBuilder.build();
      default:
        throw GuavaFamily.unsupported(type);
    }
  }
}
