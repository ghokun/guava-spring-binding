package dev.gokhun.guava.spring.binding;

import com.google.common.collect.BiMap;
import com.google.common.collect.ConcurrentHashMultiset;
import com.google.common.collect.EnumBiMap;
import com.google.common.collect.EnumMultiset;
import com.google.common.collect.ImmutableClassToInstanceMap;
import com.google.common.collect.ClassToInstanceMap;
import com.google.common.collect.MutableClassToInstanceMap;
import com.google.common.collect.EnumHashBiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableCollection;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultiset;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedMap;
import com.google.common.collect.ImmutableSortedMultiset;
import com.google.common.collect.ImmutableSortedSet;
import com.google.common.collect.LinkedHashMultiset;
import com.google.common.collect.MinMaxPriorityQueue;
import com.google.common.collect.Multiset;
import com.google.common.collect.SortedMultiset;
import com.google.common.collect.TreeMultiset;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.ResolvableType;

/**
 * Registry of the Guava types that are bound from a plain {@link Collection} or {@link Map}.
 *
 * <p>Spring Boot's binder always builds a {@code java.util.List} for collection-like targets and
 * (once a placeholder is supplied, see {@link GuavaBindHandler}) a {@code LinkedHashMap} for
 * map-like targets. The factories here turn that intermediate object into the declared Guava type.
 * Each factory also receives the declared {@link ResolvableType} so that types which need runtime
 * class tokens (for example {@link EnumBiMap}) can read them from the generics.
 */
final class GuavaTypes {

  /** Creates a Guava value from the binder's intermediate object. */
  @FunctionalInterface
  interface Factory<S> {
    Object create(S source, ResolvableType target);
  }

  static final Map<Class<?>, Factory<Collection<?>>> COLLECTIONS = new LinkedHashMap<>();
  static final Map<Class<?>, Factory<Map<?, ?>>> MAPS = new LinkedHashMap<>();

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void collection(Class<?> type, Factory<Collection<?>> factory) {
    COLLECTIONS.put(type, factory);
  }

  private static void map(Class<?> type, Factory<Map<?, ?>> factory) {
    MAPS.put(type, factory);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Class<? extends Enum> enumType(ResolvableType target, int index) {
    Class<?> resolved = target.as(Map.class).getGeneric(index).resolve();
    if (resolved == null || !resolved.isEnum()) {
      throw new IllegalArgumentException(
          "Generic parameter " + index + " of " + target + " must be an enum type");
    }
    return (Class<? extends Enum>) resolved;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <T extends Comparable> Iterable<T> comparable(Collection<?> source) {
    return (Iterable<T>) source;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Map rawMap(Map<?, ?> source) {
    return source;
  }

  static {
    collection(ImmutableCollection.class, (s, t) -> ImmutableList.copyOf(s));
    collection(ImmutableList.class, (s, t) -> ImmutableList.copyOf(s));
    collection(ImmutableSet.class, (s, t) -> ImmutableSet.copyOf(s));
    collection(ImmutableSortedSet.class, (s, t) -> ImmutableSortedSet.copyOf(comparable(s)));
    collection(ImmutableMultiset.class, (s, t) -> ImmutableMultiset.copyOf(s));
    collection(
        ImmutableSortedMultiset.class, (s, t) -> ImmutableSortedMultiset.copyOf(comparable(s)));
    collection(Multiset.class, (s, t) -> LinkedHashMultiset.create(s));
    collection(HashMultiset.class, (s, t) -> HashMultiset.create(s));
    collection(LinkedHashMultiset.class, (s, t) -> LinkedHashMultiset.create(s));
    collection(ConcurrentHashMultiset.class, (s, t) -> ConcurrentHashMultiset.create(s));
    collection(SortedMultiset.class, (s, t) -> TreeMultiset.create(comparable(s)));
    collection(TreeMultiset.class, (s, t) -> TreeMultiset.create(comparable(s)));
    collection(
        EnumMultiset.class,
        (s, t) -> {
          Class<?> element = t.as(Collection.class).getGeneric(0).resolve();
          if (element == null || !element.isEnum()) {
            throw new IllegalArgumentException("Element type of " + t + " must be an enum");
          }
          EnumMultiset<?> result = EnumMultiset.create((Class) element);
          addAll(result, s);
          return result;
        });
    collection(MinMaxPriorityQueue.class, (s, t) -> MinMaxPriorityQueue.create(comparable(s)));

    map(ImmutableMap.class, (s, t) -> ImmutableMap.copyOf(s));
    map(ImmutableSortedMap.class, (s, t) -> ImmutableSortedMap.copyOf(rawMap(s)));
    map(ImmutableClassToInstanceMap.class, (s, t) -> ImmutableClassToInstanceMap.copyOf(valuesAsKeyTypes(s)));
    map(ClassToInstanceMap.class, (s, t) -> mutableClassToInstanceMap(s));
    map(MutableClassToInstanceMap.class, (s, t) -> mutableClassToInstanceMap(s));
    map(ImmutableBiMap.class, (s, t) -> ImmutableBiMap.copyOf(s));
    map(BiMap.class, (s, t) -> HashBiMap.create(s));
    map(HashBiMap.class, (s, t) -> HashBiMap.create(s));
    map(
        EnumBiMap.class,
        (s, t) -> {
          EnumBiMap<?, ?> result = EnumBiMap.create(enumType(t, 0), enumType(t, 1));
          putAll(result, s);
          return result;
        });
    map(
        EnumHashBiMap.class,
        (s, t) -> {
          EnumHashBiMap<?, ?> result = EnumHashBiMap.create(enumType(t, 0));
          putAll(result, s);
          return result;
        });
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void addAll(Collection target, Collection<?> source) {
    target.addAll(source);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static MutableClassToInstanceMap<?> mutableClassToInstanceMap(Map<?, ?> source) {
    MutableClassToInstanceMap result = MutableClassToInstanceMap.create();
    valuesAsKeyTypes(source).forEach((k, v) -> result.putInstance((Class) k, v));
    return result;
  }

  /**
   * A ClassToInstanceMap's value type depends on its key, but the binder only knows the declared
   * value type (e.g. {@code Number}). Converts each value to its key's class.
   */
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

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void putAll(Map target, Map<?, ?> source) {
    target.putAll(source);
  }

  /** Returns true if {@code type} is a Guava map-like type that this library binds. */
  static boolean isMap(Class<?> type) {
    return MAPS.containsKey(type);
  }

  private GuavaTypes() {}
}
