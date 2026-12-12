package dev.gokhun.guava.spring.binding;

import com.google.common.collect.Range;

/** One {@code range -> value} entry; the binder-friendly shape of a {@code RangeMap} entry. */
record RangeEntry<K extends Comparable<?>, V>(Range<K> range, V value) {}
