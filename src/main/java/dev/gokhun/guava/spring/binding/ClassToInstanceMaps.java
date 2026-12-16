package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ImmutableClassToInstanceMap;
import com.google.common.collect.MutableClassToInstanceMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.ResolvableType;

/**
 * Class-to-instance maps. The binder only knows the declared value type (say {@code Number}), but a
 * value's type depends on its key, so each value is converted to its key's class.
 */
final class ClassToInstanceMaps implements GuavaFamily {

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    Map entries = valuesAsKeyTypes((Map<?, ?>) source);
    if (type.getName().equals(GuavaNames.IMMUTABLE_CLASS_TO_INSTANCE_MAP)) {
      return ImmutableClassToInstanceMap.copyOf(entries);
    }
    MutableClassToInstanceMap result = MutableClassToInstanceMap.create();
    entries.forEach((k, v) -> result.putInstance((Class) k, v));
    return result;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Map valuesAsKeyTypes(Map<?, ?> source) {
    Map result = new LinkedHashMap();
    source.forEach(
        (k, v) -> {
          Class<?> type = (Class<?>) k;
          result.put(
              k,
              type.isInstance(v) ? v : ApplicationConversionService.getSharedInstance().convert(v, type));
        });
    return result;
  }
}
