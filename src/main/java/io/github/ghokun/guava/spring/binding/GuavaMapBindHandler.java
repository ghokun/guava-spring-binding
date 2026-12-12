package io.github.ghokun.guava.spring.binding;

import java.util.LinkedHashMap;
import org.springframework.boot.context.properties.bind.AbstractBindHandler;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;

/**
 * Supplies a mutable placeholder map for Guava map targets.
 *
 * <p>Spring Boot's {@code MapBinder} instantiates the declared map type directly unless the target
 * already has a value, which fails for Guava's maps (no public constructor). With a supplied
 * {@code LinkedHashMap} the binder fills that map, and {@link GuavaMapConverter} then converts it to
 * the declared type.
 *
 * <p>{@code withSuppliedValue} is used on purpose: {@code withExistingValue} verifies the value is
 * an instance of the declared type, which a {@code LinkedHashMap} is not.
 */
final class GuavaMapBindHandler extends AbstractBindHandler {

  GuavaMapBindHandler(BindHandler parent) {
    super(parent);
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> Bindable<T> onStart(
      ConfigurationPropertyName name, Bindable<T> target, BindContext context) {
    if (target.getValue() == null && GuavaTypes.isMap(target.getType().resolve(Object.class))) {
      return super.onStart(name, target.withSuppliedValue(() -> (T) new LinkedHashMap<>()), context);
    }
    return super.onStart(name, target, context);
  }
}
