package dev.gokhun.guava.spring.binding;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker placed on the {@code Bindable} that {@link GuavaBindHandler} substitutes for Guava types
 * the binder cannot populate itself (multimaps, tables, ranges, graphs, primitive arrays, ...). {@link #value()} is the
 * originally declared type.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE_USE, ElementType.FIELD, ElementType.PARAMETER})
@interface GuavaDelegate {
  Class<?> value();
}
