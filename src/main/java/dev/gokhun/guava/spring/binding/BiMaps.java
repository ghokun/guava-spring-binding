package dev.gokhun.guava.spring.binding;

import com.google.common.collect.EnumBiMap;
import com.google.common.collect.EnumHashBiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.ImmutableBiMap;
import java.util.Map;
import org.springframework.core.ResolvableType;

/** Bimaps. The interface {@code BiMap} is built as a {@code HashBiMap}. */
final class BiMaps implements GuavaFamily {

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Map<?, ?> entries = (Map<?, ?>) source;
    switch (type.getName()) {
      case GuavaNames.IMMUTABLE_BI_MAP:
        return ImmutableBiMap.copyOf(entries);
      case GuavaNames.BI_MAP:
      case GuavaNames.HASH_BI_MAP:
        return HashBiMap.create(entries);
      case GuavaNames.ENUM_BI_MAP:
        EnumBiMap enumBiMap = EnumBiMap.create(enumType(declared, 0), enumType(declared, 1));
        enumBiMap.putAll(entries);
        return enumBiMap;
      case GuavaNames.ENUM_HASH_BI_MAP:
        EnumHashBiMap enumHashBiMap = EnumHashBiMap.create(enumType(declared, 0));
        enumHashBiMap.putAll(entries);
        return enumHashBiMap;
      default:
        throw GuavaFamily.unsupported(type);
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Class<? extends Enum> enumType(ResolvableType declared, int index) {
    Class<?> resolved = declared.as(Map.class).getGeneric(index).resolve();
    if (resolved == null || !resolved.isEnum()) {
      throw new IllegalArgumentException(
          "Generic parameter " + index + " of " + declared + " must be an enum type");
    }
    return (Class<? extends Enum>) resolved;
  }
}
