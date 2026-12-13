# guava-spring-binding

Bind Spring Boot `@ConfigurationProperties` to **Guava** types. Add the dependency and it works,
with no bean declarations.

```java
@ConfigurationProperties("app")
public record AppProperties(
    ImmutableList<String> hosts,
    ImmutableMap<String, ImmutableList<Duration>> retries,
    ImmutableListMultimap<String, String> tagsByOwner,
    ImmutableTable<String, String, Integer> quotas,
    ImmutableRangeSet<Integer> allowedPorts) {}
```

```yaml
app:
  hosts: [a.example.com, b.example.com]
  retries:
    fast: 100ms, 200ms
    slow: [1s, 5s, 30s]
  tags-by-owner:
    alice: [x, y]
  quotas:
    free:
      api: 100
      storage: 5
  allowed-ports: "[80..80], [8000..9000]"
```

> **Status:** pre-release (`0.1.0-SNAPSHOT`), not yet published to Maven Central.

## The problem

Out of the box, Spring Boot cannot bind to Guava's immutable collections:

```
java.lang.IllegalArgumentException: Could not instantiate Map type: com.google.common.collect.ImmutableMap
java.lang.IllegalArgumentException: Could not instantiate Collection type: com.google.common.collect.ImmutableList
```

Boot's binder builds the *declared* map type directly, and for collections it asks `CollectionFactory`
for the declared type, and neither can instantiate a Guava type (no public constructor). Multimaps,
tables, ranges and the like are worse: they are neither a `Map` nor a `Collection`, so the binder tries to
bind them as JavaBeans. This library fixes all of that. It started as
[this Stack Overflow answer](https://stackoverflow.com/questions/79905843/spring-boot-configurationpropertiesbinding-for-immutablemap/79990288).

## Usage

```xml
<dependency>
  <groupId>dev.gokhun</groupId>
  <artifactId>guava-spring-binding</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

That is all. The auto-configuration is registered through
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

It works for constructor binding (records) and JavaBean binding, in `.properties` and `.yml`, with
generic element types and with Guava types nested in each other
(`ImmutableMap<String, ImmutableListMultimap<String, Duration>>`). Elements are converted to their declared
type by Spring Boot as usual.

### Binding forms

| Family | Property forms |
|---|---|
| Lists, sets, multisets, arrays (`ImmutableList`, `ImmutableSet`, `ImmutableIntArray`, ...) | `a[0]=x`, `a[1]=y`, or `a=x,y`; YAML lists |
| Maps, bimaps (`ImmutableMap`, `ImmutableBiMap`, ...) | `a.key=v` (nested keys), `a[key]=v`; YAML maps |
| Multimaps | `a.key=v1,v2` or `a.key[0]=v1`; YAML `key: [v1, v2]` |
| Tables | `a.row.column=v` |
| `Range` | `a=[1..5)` (as printed by `Range.toString()`; `+∞`/`-∞` for unbounded), or `a.lower=1`, `a.upper=5`, `a.upper-bound-type=OPEN` |
| `RangeSet` | `a=[1..3],[7..9]` or `a[0]=[1..3]` |
| `RangeMap` | `a[0].range=[1..5)`, `a[0].value=x` |
| `Graph` | `a.node=succ1,succ2` (directed adjacency; self-loops allowed) |
| `ValueGraph` | `a.node.successor=value` |
| Value types (`HostAndPort`, `MediaType`, `HashCode`, ...) | a single string |

Where the declared type is an interface or abstract type, a default implementation is used, e.g.
`Multimap` becomes an `ArrayListMultimap`, `Table` a `HashBasedTable`, `Multiset` a
`LinkedHashMultiset`, `RangeSet` a `TreeRangeSet`. The complete list is in the table below.

### Behaviour worth knowing

- **Nesting:** Guava types can be nested in each other and in `java.util` types to any depth.
- **Missing property:** `null` in a record (same as Boot does for a plain `Map` or `List`); a JavaBean
  keeps its default value. **Empty value** (`a=`): an empty collection.
- **JavaBean defaults:** a `List`-like default is replaced by the bound value; a map default is merged with
  the bound entries (standard Spring Boot semantics for maps).
- **Errors name the property.** For example `Failed to bind properties under 'app.ids'` followed by the
  cause, such as `Cannot create ImmutableBiMap from {a=1, b=1}: Multiple entries with same value`.
- **Sorted types** (`ImmutableSortedSet`, `ImmutableSortedMap`, `TreeMultiset`, ...) use natural ordering,
  so elements must be `Comparable`.
- **`ClassToInstanceMap`:** each value is converted to the class of its key.
- **Graphs** are bound as directed graphs that allow self-loops.

### Known limitations

- **A bare `@DefaultValue` on a record parameter** (meaning "empty by default") fails for Guava types:
  Spring Boot instantiates the declared type itself and offers no hook. Use `@DefaultValue({"a", "b"})` with
  real values, or leave the parameter unset (it will be `null`) and normalise it in the record's compact constructor.
- Only `@ConfigurationProperties` binding is covered. A hand-built `Binder` does not pick the converters and
  bind handler up automatically.
- Guava `Network` (edges need identities), `EvictingQueue`, `ContiguousSet` and a few other types are not
  supported; see the inventory below for the reason each time.
- Existing values of types other than maps and collections (for example a JavaBean field initialised with
  `ImmutableTable.of(...)`) are replaced, not merged, when the property is bound.

### Opting out

Disable everything:

```properties
guava.spring.binding.enabled=false
```

Or replace a single piece by declaring a bean with the same name; each bean is
`@ConditionalOnMissingBean(name = ...)`: `guavaCollectionConverter`, `guavaMapConverter`,
`guavaScalarConverter`, `guavaRangeConverter`, `guavaDelegateConverter` and `guavaBindHandlerAdvisor`.
Or exclude the whole auto-configuration:

```java
@SpringBootApplication(exclude = GuavaBindingAutoConfiguration.class)
```

## How it works

Spring Boot's binder picks a binder by the declared class: `Map`, `Collection` or array targets are
populated by an aggregate binder, everything else is bound as a JavaBean or constructor-bound object.
The library hooks into that with `@ConfigurationPropertiesBinding` converters and a
`ConfigurationPropertiesBindHandlerAdvisor`, all registered by `GuavaBindingAutoConfiguration`.

**Collections.** The binder builds a `List` with elements already converted to the declared element type, then
converts it to the declared type. A converter (`GuavaCollectionConverter`) builds the Guava type from that list.
It also accepts `String` and `Object[]` sources, which is how `@DefaultValue({"a", "b"})` on a record parameter
is converted.

**Maps.** The map binder instantiates the declared map type directly unless the target already has a value,
which fails for Guava's maps. The bind handler (`GuavaBindHandler`) supplies a `LinkedHashMap` placeholder with
`Bindable.withSuppliedValue` (not `withExistingValue`, which rejects a value that is not an instance of the
declared type), and `GuavaMapConverter` converts the filled map. Because the handler runs for every nested
element, nested maps get a placeholder at each level.

**Everything else.** Multimaps, tables, ranges, graphs, primitive arrays and Guava's `Optional` are not maps or
collections. For these the bind handler replaces the target with a binder-friendly intermediate type in `onStart`
and builds the real value in `onSuccess`:

| Declared | Bound as intermediate |
|---|---|
| `Multimap<K,V>` | `Map<K, List<V>>` |
| `Table<R,C,V>` | `Map<R, Map<C,V>>` |
| `Range<C>` | record of lower, upper and bound types |
| `RangeSet<C>` | `List<Range<C>>` |
| `RangeMap<K,V>` | `List` of (range, value) records |
| `Graph<N>`, `AbstractGraph<N>` | `Map<N, List<N>>` |
| `ValueGraph<N,V>`, `AbstractValueGraph<N,V>` | `Map<N, Map<N,V>>` |
| `ImmutableIntArray`, `ImmutableLongArray`, `ImmutableDoubleArray` | `List<Integer>`, `List<Long>`, `List<Double>` |
| `Optional<T>` (Guava) | `T` |

The replaced target carries a marker annotation. After `onSuccess`, Boot still converts the result to the
replaced target, so a pass-through converter (`GuavaDelegateConverter`) accepts values that are already the
declared type and returns them unchanged. Generic types are resolved to concrete classes before they are
composed into the intermediate type, because `ResolvableType.forClassWithGenerics` would otherwise capture a
type variable by name. Range strings such as `[1..5)` are parsed by `GuavaRangeConverter`, and the other value
types by `GuavaScalarConverter`.

**Class loading.** Guava classes are loaded only for the types a consumer binds. The converters are registered for
JDK pairs (`(Collection, Collection)`, `(Map, Map)`, `(String, Object)`, ...) that Spring consults most recent
registration first, and they accept a target by its class name, so registering them references no Guava class.
Each group of types (immutable collections, multisets, bimaps, multimaps, tables, ranges, graphs, primitive
arrays, net values, ...) is built by its own small class that is loaded on first use. A consumer that binds only an
`ImmutableList` loads none of the graph, multimap, range, net, hash or primitive-array classes, and the
auto-configuration does not fail on a Guava version that lacks some of them.

A bare `@DefaultValue` on a record parameter fails because `ValueObjectBinder` instantiates the declared type
itself, before the handler or converters are involved.

## Compatibility

| | |
|---|---|
| Spring Boot | **4.2.0** (built and tested against it) |
| Java | **17+**; built and tested on 17, 21 and 25 in CI |
| Guava | **33.8.0-jre** |

Spring Boot 3.x is not tested and not claimed. The Boot APIs used (`ConfigurationPropertiesBindHandlerAdvisor`,
`@ConfigurationPropertiesBinding`, `Bindable.withSuppliedValue`) have existed for many releases, so it may well
work, but the project targets the current Boot line.

## Supported types

The public types of Guava 33.8.0-jre that could plausibly hold configuration, and how each is handled.
The tables were generated from the jar.

**Bound as** is the concrete type you get when the declared type is an interface or an abstract class
(`Multimap` is built as an `ArrayListMultimap`); `—` means the declared type is built as is.

| | |
|---|---|
| ✅ **Supported** | Bound by this library. |
| 🟢 **Native** | An enum; Spring Boot binds enums itself, no library involved. |
| ⛔ **Not supported** | Could hold configuration but is not supported; the reason is given. |

Not listed: static utility classes and helpers (`Lists`, `Maps`, `Ints`, `Ordering`, `Graphs`, ...), builders,
decorator base classes (`Forwarding*`), exceptions, annotations and whole packages with nothing to bind
(`io`, `math`, `escape`, `eventbus`, `cache`, `html`, `xml`, `util.concurrent`). Nested types such as
`ImmutableMap.Builder`, `Table.Cell` or `Multiset.Entry` are builders and views, not binding targets.
Mutable and immutable variants are both listed. `Optional` below is Guava's `com.google.common.base.Optional`;
Spring Boot already handles `java.util.Optional`.

#### `com.google.common.base`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `CaseFormat` | 🟢 Native |  | enum; Spring Boot binds enums itself |
| `Optional` | ✅ Supported | — | bound as its content; absent when the property is missing |
| `StandardSystemProperty` | 🟢 Native |  | enum; Spring Boot binds enums itself |

#### `com.google.common.collect`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `ArrayListMultimap` | ✅ Supported | — |  |
| `ArrayTable` | ✅ Supported | — | row/column keys are taken from the bound data |
| `BiMap` | ✅ Supported | `HashBiMap` |  |
| `BoundType` | 🟢 Native |  | enum; Spring Boot binds enums itself |
| `ClassToInstanceMap` | ✅ Supported | `MutableClassToInstanceMap` |  |
| `ConcurrentHashMultiset` | ✅ Supported | — |  |
| `ContiguousSet` | ⛔ Not supported |  | needs a `DiscreteDomain` in addition to a range |
| `EnumBiMap` | ✅ Supported | — | key and value types must be enums |
| `EnumHashBiMap` | ✅ Supported | — | key type must be an enum |
| `EnumMultiset` | ✅ Supported | — | element type must be an enum |
| `EvictingQueue` | ⛔ Not supported |  | needs a maximum size, which a flat collection property cannot express |
| `HashBasedTable` | ✅ Supported | — |  |
| `HashBiMap` | ✅ Supported | — |  |
| `HashMultimap` | ✅ Supported | — |  |
| `HashMultiset` | ✅ Supported | — |  |
| `ImmutableBiMap` | ✅ Supported | — | duplicate values fail with the property name |
| `ImmutableClassToInstanceMap` | ✅ Supported | — | `a[java.lang.Integer]=1`; each value is converted to its key class |
| `ImmutableCollection` | ✅ Supported | `ImmutableList` |  |
| `ImmutableList` | ✅ Supported | — | `a[0]=x`, `a=x,y`, YAML lists |
| `ImmutableListMultimap` | ✅ Supported | — |  |
| `ImmutableMap` | ✅ Supported | — | `a.key=v`, `a[key]=v`, YAML maps |
| `ImmutableMultimap` | ✅ Supported | `ImmutableListMultimap` |  |
| `ImmutableMultiset` | ✅ Supported | — | repeated elements are counted |
| `ImmutableRangeMap` | ✅ Supported | — |  |
| `ImmutableRangeSet` | ✅ Supported | — |  |
| `ImmutableSet` | ✅ Supported | — | duplicates collapse, order kept |
| `ImmutableSetMultimap` | ✅ Supported | — |  |
| `ImmutableSortedMap` | ✅ Supported | — | keys sorted naturally |
| `ImmutableSortedMultiset` | ✅ Supported | — | natural ordering |
| `ImmutableSortedSet` | ✅ Supported | — | natural ordering; elements must be `Comparable` |
| `ImmutableTable` | ✅ Supported | — |  |
| `LinkedHashMultimap` | ✅ Supported | — |  |
| `LinkedHashMultiset` | ✅ Supported | — |  |
| `LinkedListMultimap` | ✅ Supported | — |  |
| `ListMultimap` | ✅ Supported | `ArrayListMultimap` |  |
| `MinMaxPriorityQueue` | ✅ Supported | — | natural ordering |
| `Multimap` | ✅ Supported | `ArrayListMultimap` | `a.key=v1,v2` or `a.key[0]=v` |
| `Multiset` | ✅ Supported | `LinkedHashMultiset` |  |
| `MutableClassToInstanceMap` | ✅ Supported | — |  |
| `Range` | ✅ Supported | — | `[1..5)` or `lower`/`upper`/`lower-bound-type`/`upper-bound-type` |
| `RangeMap` | ✅ Supported | `TreeRangeMap` | `a[0].range=[1..5)`, `a[0].value=x` |
| `RangeSet` | ✅ Supported | `TreeRangeSet` | `[1..3],[7..9]` or indexed |
| `RowSortedTable` | ✅ Supported | `TreeBasedTable` |  |
| `SetMultimap` | ✅ Supported | `LinkedHashMultimap` |  |
| `SortedMultiset` | ✅ Supported | `TreeMultiset` |  |
| `SortedSetMultimap` | ✅ Supported | `TreeMultimap` |  |
| `Table` | ✅ Supported | `HashBasedTable` | `a.row.column=v` |
| `TreeBasedTable` | ✅ Supported | — |  |
| `TreeMultimap` | ✅ Supported | — |  |
| `TreeMultiset` | ✅ Supported | — |  |
| `TreeRangeMap` | ✅ Supported | — |  |
| `TreeRangeSet` | ✅ Supported | — |  |

#### `com.google.common.graph`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `AbstractGraph` | ✅ Supported | `MutableGraph` | `a.node=succ1,succ2`; for APIs that declare the abstract base class |
| `AbstractValueGraph` | ✅ Supported | `MutableValueGraph` | `a.node.successor=value`; for APIs that declare the abstract base class |
| `Graph` | ✅ Supported | `MutableGraph` | `a.node=succ1,succ2` (directed adjacency map, self-loops allowed) |
| `ImmutableGraph` | ✅ Supported | — |  |
| `ImmutableNetwork` | ⛔ Not supported |  | edges need identities |
| `ImmutableValueGraph` | ✅ Supported | — |  |
| `MutableGraph` | ✅ Supported | — |  |
| `MutableNetwork` | ⛔ Not supported |  | edges need identities |
| `MutableValueGraph` | ✅ Supported | — |  |
| `Network` | ⛔ Not supported |  | edges need identities, which a property tree cannot express |
| `ValueGraph` | ✅ Supported | `MutableValueGraph` | `a.node.successor=value`; directed |

#### `com.google.common.hash`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `HashCode` | ✅ Supported | — | hex string |

#### `com.google.common.net`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `HostAndPort` | ✅ Supported | — | `host:port` |
| `HostSpecifier` | ✅ Supported | — |  |
| `InternetDomainName` | ✅ Supported | — |  |
| `MediaType` | ✅ Supported | — | `application/json; charset=utf-8` |

#### `com.google.common.primitives`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `ImmutableDoubleArray` | ✅ Supported | — |  |
| `ImmutableIntArray` | ✅ Supported | — | `1,2,3` or indexed |
| `ImmutableLongArray` | ✅ Supported | — |  |
| `UnsignedInteger` | ✅ Supported | — |  |
| `UnsignedLong` | ✅ Supported | — |  |

#### `com.google.common.reflect`

| Type | Status | Bound as | Notes |
|---|---|---|---|
| `ImmutableTypeToInstanceMap` | ⛔ Not supported |  | keys are `TypeToken`s |
| `MutableTypeToInstanceMap` | ⛔ Not supported |  | keys are `TypeToken`s |
| `TypeToInstanceMap` | ⛔ Not supported |  | keys are `TypeToken`s |

## Building

Requires JDK 17+ and Maven.

```
mvn verify
```

## License

Apache License 2.0, see [LICENSE](LICENSE).
