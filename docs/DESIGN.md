# Design

How `guava-spring-binding` makes Spring Boot's `@ConfigurationProperties` binder work with Guava
types, what was verified along the way, and where the approach is fragile.

Everything below was checked against **Spring Boot 4.2.0** (Spring Framework 7.1.0) and **Guava
33.8.0-jre**, by reading the Boot sources and by tests in this repository. Where something is an
inference rather than something a test pins down, it says so.

## 1. The problem, reproduced

`WithoutLibraryTest` binds a record with no converters or advisor registered:

| Declared type | Failure |
|---|---|
| `ImmutableMap<String,String>` | `Failed to bind properties under 'app.map'` ← `Could not instantiate Map type: com.google.common.collect.ImmutableMap` ← `InstantiationException` |
| `ImmutableList<String>` | `Failed to bind properties under 'app.list'` ← `Could not instantiate Collection type: com.google.common.collect.ImmutableList` ← `InstantiationException` |

So the problem is not limited to maps, and it is the same on the current Boot line as in the original
question. The test stays in the suite as a permanent negative test: if a future Boot fixes this, it
fails and tells us the library (or part of it) can go.

## 2. Why it fails (Boot 4.2.0 sources)

`Binder` picks an `AggregateBinder` purely by the declared class (`Binder.getAggregateBinder`): `Map` ⇒
`MapBinder`, `Collection` ⇒ `CollectionBinder`, arrays ⇒ `ArrayBinder`. Anything else is bound as a
data object (constructor or JavaBean binding).

- **`CollectionBinder`** always builds a `java.util.List` (`CollectionFactory.createCollection(List.class, ...)`),
  and only *afterwards* is the result converted to the declared type with `BindConverter`. The failure for
  `ImmutableList` therefore comes from the conversion step, which falls back to Spring's generic
  collection converters, which try to instantiate the declared type. A converter fixes it.
- **`MapBinder`** is different. `createMap(target)` instantiates the *declared* type
  (`CollectionFactory.createMap(target.getType().resolve())`) **unless `target.getValue() != null`**, in which
  case it uses `Map.class` (a `LinkedHashMap`). That happens before any conversion, so a converter alone
  cannot help; a placeholder value must be supplied. `AggregateBinder.bind` then calls `merge(existing, result)`
  and the final `handleBindResult` converts the map to the declared type.
- **Anything that is not a `Map`, `Collection` or array** (`Multimap`, `Table`, `Range`, `RangeSet`,
  `ImmutableIntArray`, graphs, ...) goes to the JavaBean/constructor binders and fails there: an interface or
  a class without a usable constructor.

## 3. Verdict on the original snippet

`OriginalSnippetTest` contains the snippet verbatim (lambda converters, `isAssignableFrom` check,
`withSuppliedValue`) and runs it on Boot 4.2.0 without any of this library's code.

- **Works as-is** for `ImmutableList`, `ImmutableSet`, `ImmutableSortedSet`, `ImmutableMap`,
  `ImmutableSortedMap`, bound into a **record**. The lambda converters are fine: Boot resolves the
  `<source, target>` types from the `@Bean` method's generic return type, not from the lambda.
- **`ImmutableBiMap` fails with the snippet.** The handler's `ImmutableMap.class.isAssignableFrom(...)` check does
  supply a placeholder map for `ImmutableBiMap` (and `ImmutableSortedMap`, which is why that one works: it has its
  own converter). But no converter targets `ImmutableBiMap`, and Spring does not apply a
  `Converter<Map, ImmutableMap>` to an `ImmutableBiMap` target, so conversion falls to `MapToMapConverter`, which
  tries to instantiate `ImmutableBiMap`: `Could not instantiate Map type: ...ImmutableBiMap`.
  (Initially I expected the `ImmutableMap` converter to be picked through the class hierarchy and silently return the
  wrong type. The test showed that is not what happens.)
- **Not a problem for the five types, but a gap for everything else:** the snippet handles exactly the types it has
  converters for. This library keeps its structure and generalises it.

## 4. Is `ConfigurationPropertiesBindHandlerAdvisor` still the right route?

Yes. In 4.2.0 `ConfigurationPropertiesBinder` creates the binder itself:

```java
new Binder(getConfigurationPropertySources(), getPropertySourcesPlaceholdersResolver(),
           getConversionServices(), getPropertyEditorInitializer(), null, null);
```

The data-object binders are hard-wired inside `Binder` (`ValueObjectBinder`, `JavaBeanBinder`), and the aggregate
binders are chosen by a fixed `if` chain. The only inputs an application or a library can contribute are:

1. `@ConfigurationPropertiesBinding` converters (collected by `ConversionServiceDeducer`), and
2. `ConfigurationPropertiesBindHandlerAdvisor` beans (applied around the handler chain for every
   `@ConfigurationProperties` bean).

Alternatives considered:

| Alternative | Why not |
|---|---|
| Converters only | Fixes collections, cannot fix maps (instantiation happens before conversion) or non-aggregate types. |
| Own `Binder` / `DataObjectBinder` | Not pluggable; `ConfigurationPropertiesBinder` builds its own `Binder`. Replacing it would mean copying large parts of Boot. |
| `BindConstructorProvider` | Only affects which constructor is bound, not aggregate types. |
| A `PropertyEditor` initializer | Not exposed to applications for `@ConfigurationProperties`, and editors cannot help `MapBinder`. |
| Wrapper types / Guava-aware property classes | Pushes the problem to every user. |

So: converters for the conversion step, one bind handler for everything the binder cannot do on its own.

## 5. How the library works

Four mechanisms, all wired by `GuavaBindingAutoConfiguration`:

### 5.1 Collections: converters (`GuavaCollectionConverter`)
The binder produces a `List` with elements already converted to the declared element type (so
`ImmutableMap<String, ImmutableList<Duration>>` yields `Duration`s, verified in `CoreBindingTest`). A
`ConditionalGenericConverter` turns that list into the declared type via a registry (`GuavaTypes.COLLECTIONS`).

Converters are `GenericConverter`s matching the **exact** declared type, not lambdas: Spring walks the target's class
hierarchy when looking up converters, so a converter registered for `ImmutableSet` would otherwise also be offered for
subtype targets without their own. The factories also receive the declared `ResolvableType`, so types that need a
class token (`EnumMultiset`, `EnumBiMap`, `EnumHashBiMap`) read it from the generics.

The converters additionally accept `String` and `Object[]` sources. That is for `@DefaultValue({"a","b"})` on
record parameters, which Boot converts directly from the annotation's `String[]` to the declared type.

### 5.2 Maps: placeholder + converter (`GuavaBindHandler`, `GuavaMapConverter`)
For a target in `GuavaTypes.MAPS` the handler returns `target.withSuppliedValue(() -> new LinkedHashMap<>())`.
`withSuppliedValue` and not `withExistingValue` is deliberate: `withExistingValue` checks
`type.isInstance(value)` against the declared type and a `LinkedHashMap` is not an `ImmutableMap`. `MapBinder` then
fills the placeholder and the converter produces the Guava type.

The snippet's `isAssignableFrom(ImmutableMap)` check is replaced by registry membership: a type gets a placeholder if
and only if there is a converter for it. That removes the `ImmutableBiMap` gap above and makes `BiMap`, `HashBiMap`, `EnumBiMap`,
`EnumHashBiMap`, `ImmutableSortedMap` and the `ClassToInstanceMap` family follow the same path.

### 5.3 Everything else: delegates (`GuavaDelegates`, `GuavaBindHandler`, `GuavaDelegateConverter`)
For types that are not maps or collections the handler swaps the target for a binder-friendly **intermediate
type** in `onStart`, and builds the real value in `onSuccess`:

| Declared | Bound as |
|---|---|
| `Multimap<K,V>` | `Map<K, List<V>>` |
| `Table<R,C,V>` | `Map<R, Map<C,V>>` |
| `Range<C>` | `RangeSpec<C>` (record: lower, upper, bound types) |
| `RangeSet<C>` | `List<Range<C>>` |
| `RangeMap<K,V>` | `List<RangeEntry<K,V>>` (record: range, value) |
| `Graph<N>` / `ValueGraph<N,V>` | `Map<N, List<N>>` / `Map<N, Map<N,V>>` |
| `ImmutableIntArray` (etc.) | `List<Integer>` |
| `com.google.common.base.Optional<T>` | `T` |

The replacement `Bindable` carries a marker annotation (`@GuavaDelegate(DeclaredType.class)`). This is the
fragile part, so it is worth being explicit about **why a pass-through converter is needed**. `Binder.handleBindResult`
ends with `context.getConverter().convert(result, target)` where `target` is the *replaced* bindable. After
`onSuccess` returns the real `Multimap`, Boot still tries to convert it to `Map<K, List<V>>`. `GuavaDelegateConverter`
accepts exactly that case (target carries the marker, source is an instance of the marked type) and returns the value
unchanged.

Two traps found while building this, both covered by tests:

- **Converter pair specificity.** An initial `(Object, Object)` pair lost to Spring's built-in
  `ObjectToCollectionConverter` for `ImmutableIntArray → List`, which wrapped the array in a singleton list
  (`ClassCastException: Cannot cast ArrayList to ImmutableIntArray`). Spring searches source types first, so the pass-through
  is registered per delegate type as `(DelegateType, Object)`.
- **`ResolvableType.forClassWithGenerics` resolves type variables by name.** Passing a generic that is still a type
  variable named `V` (from `HashBasedTable<R,C,V>`) into `Map<K,V>` got it captured by the map's own `V`, producing
  `Map<String, Map<String, Map<String,Integer>>>`. All generics are therefore *detached* (resolved to concrete
  classes) before being composed.

Scalar values go through the normal path: `Binder.bindProperty` converts the value to the (replaced)
target, so `RangeSet` from `"[1..3],[7..9]"` needs a `String → Range` converter (`GuavaRangeConverter`) because
comma-split elements are converted by the collection binder and do not pass through the handler again.

### 5.4 Value types (`GuavaScalarConverter`, `GuavaRangeConverter`)
`String → HostAndPort, HostSpecifier, InternetDomainName, MediaType, HashCode, UnsignedInteger, UnsignedLong,
CacheBuilderSpec` and `String → Range` (`[1..5)`, `(1..5]`, `[1..+∞)`, `(-∞..5]`). Range endpoints are converted
to the declared endpoint type through `ApplicationConversionService`.

## 6. Behaviour of the `onStart` check (`target.getValue() == null`)

Checked in `EdgeCaseTest` and `CoreBindingTest`:

| Case | Result |
|---|---|
| **Nested** maps (`ImmutableMap<String, ImmutableMap<..>>`, `Map` of multimaps, ...) | Works, no handler change needed. `Binder` invokes the handler for every nested element, so each level gets its own placeholder. In `MapBinder.EntryBinder.getEntryName` a value type outside `java.lang` that is not an enum is never "scalar", so the entry key is chopped one element below the root and the rest is bound recursively. |
| **Missing property** | `null` in a record (Boot returns `null` when `MapBinder` finds nothing: `map.isEmpty() ? null : map`); JavaBean keeps its field default. Same as for a plain `Map`/`List`. |
| **Empty value** (`a=`) | Empty collection. |
| **JavaBean field with a default** (`ImmutableMap.of("d","1")`) | `target.getValue()` is non-null, so *no* placeholder is supplied. `MapBinder` then uses `Map.class` for the new map and `merge(...)` combines it with the default; for an immutable existing value `merge` falls back to a new map. Result: defaults are **merged** for maps and **replaced** for lists, which is Boot's normal semantics. |
| **`ImmutableSortedMap`** | Same path as `ImmutableMap`; it has its own converter and keys come out sorted. |
| **`ImmutableMap.class.isAssignableFrom` and `ImmutableBiMap`** | It does cover `ImmutableBiMap` and `ImmutableSortedMap` (subclasses), which is a problem only when there is no matching converter (§3). The registry makes the two always agree. |
| **Relaxed keys** (`a-b` and `aB` in one map) | Kept as separate keys. No duplicate-key error is possible from properties. |
| **Bare `@DefaultValue`** on a record parameter | **Fails, and cannot be fixed from outside**: `ValueObjectBinder.getNewDefaultValueInstanceIfPossible` calls `CollectionFactory.createCollection/createMap(declaredType)` directly, bypassing both the handler and the converters. Pinned by `EdgeCaseTest.bareDefaultValueIsAKnownLimitation`. Workarounds are in the README. |

## 7. Error messages

Failures inside `copyOf` surface as `Failed to bind properties under '<property>'` (added by Boot) with the cause
chain below it. The converters wrap `RuntimeException`s so the message names the type and the input:

```
Failed to bind properties under 'p.bi-map' to ImmutableBiMap<String, Integer>
  ← ConversionFailedException ...
  ← IllegalArgumentException: Cannot create ImmutableBiMap from {a=1, b=1}: Multiple entries with same value: b=1 and a=1
```

- **Duplicate `BiMap` values**, **non-comparable sorted elements/keys**: covered (`EdgeCaseTest`, `ConverterErrorTest`).
- **Null values** (`ImmutableMap.copyOf` throws): wrapped the same way, tested on the converter. As far as I can tell they
  cannot actually come from property sources: the binder never binds a property to `null`, an empty string stays `""`.
- **Invalid scalars/ranges/elements** name the property (`bad.range`, `bad.host`, `bad.multimap.k`).
- A sorted set of exactly one non-`Comparable` element does not fail: Guava never compares a single element.

## 8. Risks and what would break on a Boot upgrade

The delegate mechanism leans on internals that are public API but not designed for this:

1. `Binder.bind` honours the `Bindable` returned by `onStart` for the rest of the call (also for `onSuccess`, and for the final conversion).
2. `Bindable.withAnnotations` annotations are visible to converters (`TypeDescriptor.getAnnotation`).
3. Spring's converter lookup order (source hierarchy first), for the pass-through pairs.
4. The aggregate binders' behaviour for `Map<K, List<V>>` etc. and the "nested map" key chopping in `MapBinder.EntryBinder`.

All four are exercised by the tests, so a Boot release that changes them shows up as test failures in CI. The
collection/map path (5.1, 5.2) relies only on the long-standing public API the original snippet used.

## 9. Tooling decisions

- **Maven**, not Gradle: no strong reason for Gradle; Maven keeps the build to a single `pom.xml` with the Spring Boot
  parent managing plugin versions, and Maven Central publishing (planned later) is straightforward.
- **Java 17 baseline**: Spring Boot 4 requires 17+. Built with `--release 17`; CI runs 17, 21 and 25.
- **Versions** (checked on Maven Central on 2026-12-12): Spring Boot 4.2.0 (latest `release`), Guava 33.8.0-jre (latest `release`).
- Builds and tests were run in Docker (`maven:3.9-eclipse-temurin-*`); nothing was installed on the host.
- Dependencies: `spring-boot-autoconfigure` and `guava` at compile scope. The library does not pull in
  `spring-boot-starter`; applications already have it.
