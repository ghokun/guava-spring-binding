package dev.gokhun.guava.spring.binding;

/** One {@code range -> value} entry; the binder-friendly shape of a {@code RangeMap} entry. */
record RangeEntry<K extends Comparable<?>, V>(RangeSpec<K> range, V value) {}
