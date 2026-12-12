package dev.gokhun.guava.spring.binding;

import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.bind.AbstractBindHandler;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.core.annotation.AnnotationUtils;

/**
 * The bind handler behind the library. It does two jobs, both because Spring Boot's binder can only
 * populate types it can instantiate and recognise as a {@code Map}, {@code Collection} or array:
 *
 * <ol>
 *   <li><b>Guava maps</b> ({@link GuavaTypes#MAPS}): supplies a mutable {@code LinkedHashMap}
 *       placeholder. Boot's {@code MapBinder} instantiates the declared map type directly unless the
 *       target already has a value, which fails for Guava's maps (no public constructor). The
 *       placeholder is filled by the binder and then converted by {@link GuavaMapConverter}.
 *       {@code withSuppliedValue} is used on purpose: {@code withExistingValue} verifies the value
 *       is an instance of the declared type, which a {@code LinkedHashMap} is not.
 *   <li><b>Everything else</b> ({@link GuavaDelegates}): multimaps, tables, ranges, primitive
 *       arrays and Guava's {@code Optional} are not maps or collections, so the binder would try to
 *       bind them as JavaBeans. The target is replaced by a binder-friendly intermediate type
 *       (for example {@code Map<K, List<V>>} for a {@code Multimap}); {@link #onSuccess} builds
 *       the real value, and {@link GuavaDelegateConverter} lets Boot's final
 *       {@code convert(result, target)} step accept it.
 * </ol>
 */
final class GuavaBindHandler extends AbstractBindHandler {

  GuavaBindHandler(BindHandler parent) {
    super(parent);
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> Bindable<T> onStart(
      ConfigurationPropertyName name, Bindable<T> target, BindContext context) {
    Class<?> type = target.getType().resolve(Object.class);
    GuavaDelegates.Delegate delegate = GuavaDelegates.DELEGATES.get(type);
    if (delegate != null) {
      Annotation marker =
          AnnotationUtils.synthesizeAnnotation(Map.of("value", type), GuavaDelegate.class, null);
      Annotation[] annotations = Arrays.copyOf(target.getAnnotations(), target.getAnnotations().length + 1);
      annotations[annotations.length - 1] = marker;
      Bindable<?> replacement =
          Bindable.of(delegate.intermediate().apply(target.getType())).withAnnotations(annotations);
      return super.onStart(name, (Bindable<T>) replacement, context);
    }
    if (target.getValue() == null && GuavaTypes.isMap(type)) {
      return super.onStart(name, target.withSuppliedValue(() -> (T) new LinkedHashMap<>()), context);
    }
    return super.onStart(name, target, context);
  }

  @Override
  public Object onSuccess(
      ConfigurationPropertyName name, Bindable<?> target, BindContext context, Object result) {
    GuavaDelegate marker = target.getAnnotation(GuavaDelegate.class);
    if (marker != null && !marker.value().isInstance(result)) {
      GuavaDelegates.Delegate delegate = GuavaDelegates.DELEGATES.get(marker.value());
      try {
        result = delegate.create().apply(result);
      } catch (RuntimeException ex) {
        throw new IllegalArgumentException(
            "Cannot create " + marker.value().getSimpleName() + " from " + result + ": " + ex.getMessage(), ex);
      }
    }
    return super.onSuccess(name, target, context, result);
  }
}
