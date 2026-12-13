package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ArrayTable;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import com.google.common.collect.TreeBasedTable;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.core.ResolvableType;

/**
 * Tables, bound as {@code Map<R, Map<C, V>>}. {@code Table} is built as a {@code HashBasedTable},
 * {@code RowSortedTable} as a {@code TreeBasedTable}.
 */
final class Tables implements GuavaFamily {

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    return Shapes.map(
        Shapes.generic(declared, Table.class, 0),
        Shapes.map(Shapes.generic(declared, Table.class, 1), Shapes.generic(declared, Table.class, 2)));
  }

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Map<Object, Map<Object, Object>> rows = (Map<Object, Map<Object, Object>>) source;
    switch (type.getSimpleName()) {
      case "Table":
      case "HashBasedTable":
        return fill(HashBasedTable.create(), rows);
      case "RowSortedTable":
      case "TreeBasedTable":
        return fill((Table) TreeBasedTable.create(), rows);
      case "ArrayTable":
        Set<Object> columns = new LinkedHashSet<>();
        rows.values().forEach(row -> columns.addAll(row.keySet()));
        return fill((Table) ArrayTable.create(rows.keySet(), columns), rows);
      case "ImmutableTable":
        ImmutableTable.Builder builder = ImmutableTable.builder();
        rows.forEach((r, row) -> row.forEach((c, v) -> builder.put(r, c, v)));
        return builder.build();
      default:
        throw GuavaFamily.unsupported(type);
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Table fill(Table target, Map<Object, Map<Object, Object>> rows) {
    rows.forEach((r, row) -> row.forEach((c, v) -> target.put(r, c, v)));
    return target;
  }
}
