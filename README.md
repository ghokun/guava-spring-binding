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
[this Stack Overflow answer](https://stackoverflow.com/questions/79905843/spring-boot-configurationpropertiesbinding-for-immutablemap/79990288);
[docs/DESIGN.md](docs/DESIGN.md) explains how it works and what changed compared to the snippet.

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

Every public top-level class and interface of Guava 33.8.0-jre, with how it is handled
(the table was generated from the jar, and a test keeps its ✅ rows in sync with the code).

| | |
|---|---|
| ✅ **Supported** | Bound by this library. |
| 🟢 **Native** | An enum; Spring Boot binds enums itself, no library involved. |
| ⛔ **Not supported** | Could hold configuration but is not supported; the reason is given. |
| ➖ **n/a** | Not a configuration value: a static utility class, a functional or behavioural interface, a runtime object (cache, executor, event bus, ...), an exception, an annotation. Nothing to bind. |

Nested types such as `ImmutableMap.Builder`, `Table.Cell` or `Multiset.Entry` are builders and views, not binding targets.
Mutable and immutable variants are both listed. `Optional` below is Guava's `com.google.common.base.Optional`;
Spring Boot already handles `java.util.Optional`.

#### `com.google.common.annotations`

| Type | Status | Notes |
|---|---|---|
| `Beta` | ➖ n/a | annotation |
| `GwtCompatible` | ➖ n/a | annotation |
| `GwtIncompatible` | ➖ n/a | annotation |
| `J2ktIncompatible` | ➖ n/a | annotation |
| `VisibleForTesting` | ➖ n/a | annotation |

#### `com.google.common.base`

| Type | Status | Notes |
|---|---|---|
| `Ascii` | ➖ n/a | static utility class |
| `CaseFormat` | 🟢 Native | enum; Spring Boot binds enums itself |
| `CharMatcher` | ➖ n/a | behaviour or helper, not a value |
| `Charsets` | ➖ n/a | static utility class |
| `Converter` | ➖ n/a | behaviour or helper, not a value |
| `Defaults` | ➖ n/a | static utility class |
| `Enums` | ➖ n/a | static utility class |
| `Equivalence` | ➖ n/a | behaviour or helper, not a value |
| `FinalizablePhantomReference` | ➖ n/a | static utility class |
| `FinalizableReference` | ➖ n/a | behaviour or helper, not a value |
| `FinalizableReferenceQueue` | ➖ n/a | behaviour or helper, not a value |
| `FinalizableSoftReference` | ➖ n/a | static utility class |
| `FinalizableWeakReference` | ➖ n/a | static utility class |
| `Function` | ➖ n/a | behaviour or helper, not a value |
| `Functions` | ➖ n/a | static utility class |
| `Joiner` | ➖ n/a | behaviour or helper, not a value |
| `MoreObjects` | ➖ n/a | static utility class |
| `Objects` | ➖ n/a | static utility class |
| `Optional` | ✅ Supported | bound as its content; absent when the property is missing |
| `Preconditions` | ➖ n/a | static utility class |
| `Predicate` | ➖ n/a | behaviour or helper, not a value |
| `Predicates` | ➖ n/a | static utility class |
| `Splitter` | ➖ n/a | behaviour or helper, not a value |
| `StandardSystemProperty` | 🟢 Native | enum; Spring Boot binds enums itself |
| `Stopwatch` | ➖ n/a | behaviour or helper, not a value |
| `Strings` | ➖ n/a | static utility class |
| `Supplier` | ➖ n/a | behaviour or helper, not a value |
| `Suppliers` | ➖ n/a | static utility class |
| `Throwables` | ➖ n/a | static utility class |
| `Ticker` | ➖ n/a | behaviour or helper, not a value |
| `Utf8` | ➖ n/a | static utility class |
| `Verify` | ➖ n/a | static utility class |
| `VerifyException` | ➖ n/a | exception type |

#### `com.google.common.base.internal`

| Type | Status | Notes |
|---|---|---|
| `Finalizer` | ➖ n/a |  |

#### `com.google.common.cache`

| Type | Status | Notes |
|---|---|---|
| `AbstractCache` | ➖ n/a | runtime cache object |
| `AbstractLoadingCache` | ➖ n/a | runtime cache object |
| `Cache` | ➖ n/a | runtime cache object |
| `CacheBuilder` | ➖ n/a | runtime cache object |
| `CacheBuilderSpec` | ✅ Supported | `maximumSize=10,expireAfterWrite=5m` |
| `CacheLoader` | ➖ n/a | runtime cache object |
| `CacheStats` | ➖ n/a | runtime cache object |
| `ForwardingCache` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingLoadingCache` | ➖ n/a | decorator base class for your own implementations |
| `LoadingCache` | ➖ n/a | runtime cache object |
| `RemovalCause` | 🟢 Native | enum; Spring Boot binds enums itself |
| `RemovalListener` | ➖ n/a | runtime cache object |
| `RemovalListeners` | ➖ n/a | static utility class |
| `RemovalNotification` | ➖ n/a | runtime cache object |
| `Weigher` | ➖ n/a | runtime cache object |

#### `com.google.common.collect`

| Type | Status | Notes |
|---|---|---|
| `AbstractIterator` | ➖ n/a | helper or runtime object, not a value |
| `AbstractSequentialIterator` | ➖ n/a | helper or runtime object, not a value |
| `ArrayListMultimap` | ✅ Supported |  |
| `ArrayTable` | ✅ Supported | row/column keys are taken from the bound data |
| `BiMap` | ✅ Supported | bound as `HashBiMap` |
| `BoundType` | 🟢 Native | enum; Spring Boot binds enums itself |
| `ClassToInstanceMap` | ✅ Supported | bound as `MutableClassToInstanceMap` |
| `Collections2` | ➖ n/a | static utility class |
| `Comparators` | ➖ n/a | static utility class |
| `ComparisonChain` | ➖ n/a | helper or runtime object, not a value |
| `ComputationException` | ➖ n/a | exception type |
| `ConcurrentHashMultiset` | ✅ Supported |  |
| `ContiguousSet` | ⛔ Not supported | needs a `DiscreteDomain` in addition to a range |
| `DiscreteDomain` | ➖ n/a | helper or runtime object, not a value |
| `EnumBiMap` | ✅ Supported | key and value types must be enums |
| `EnumHashBiMap` | ✅ Supported | key type must be an enum |
| `EnumMultiset` | ✅ Supported | element type must be an enum |
| `EvictingQueue` | ⛔ Not supported | needs a maximum size, which a flat collection property cannot express |
| `FluentIterable` | ➖ n/a | helper or runtime object, not a value |
| `ForwardingBlockingDeque` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingCollection` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingConcurrentMap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingDeque` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingIterator` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingList` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingListIterator` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingListMultimap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingMap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingMapEntry` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingMultimap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingMultiset` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingNavigableMap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingNavigableSet` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingObject` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingQueue` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSet` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSetMultimap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSortedMap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSortedMultiset` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSortedSet` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingSortedSetMultimap` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingTable` | ➖ n/a | decorator base class for your own implementations |
| `HashBasedTable` | ✅ Supported |  |
| `HashBiMap` | ✅ Supported |  |
| `HashMultimap` | ✅ Supported |  |
| `HashMultiset` | ✅ Supported |  |
| `ImmutableBiMap` | ✅ Supported | duplicate values fail with the property name |
| `ImmutableClassToInstanceMap` | ✅ Supported | `a[java.lang.Integer]=1`; each value is converted to its key class |
| `ImmutableCollection` | ✅ Supported | bound as an `ImmutableList` |
| `ImmutableList` | ✅ Supported | `a[0]=x`, `a=x,y`, YAML lists |
| `ImmutableListMultimap` | ✅ Supported |  |
| `ImmutableMap` | ✅ Supported | `a.key=v`, `a[key]=v`, YAML maps |
| `ImmutableMultimap` | ✅ Supported | bound as `ImmutableListMultimap` |
| `ImmutableMultiset` | ✅ Supported | repeated elements are counted |
| `ImmutableRangeMap` | ✅ Supported |  |
| `ImmutableRangeSet` | ✅ Supported |  |
| `ImmutableSet` | ✅ Supported | duplicates collapse, order kept |
| `ImmutableSetMultimap` | ✅ Supported |  |
| `ImmutableSortedMap` | ✅ Supported | keys sorted naturally |
| `ImmutableSortedMultiset` | ✅ Supported | natural ordering |
| `ImmutableSortedSet` | ✅ Supported | natural ordering; elements must be `Comparable` |
| `ImmutableTable` | ✅ Supported |  |
| `Interner` | ➖ n/a | helper or runtime object, not a value |
| `Interners` | ➖ n/a | static utility class |
| `Iterables` | ➖ n/a | static utility class |
| `Iterators` | ➖ n/a | static utility class |
| `LinkedHashMultimap` | ✅ Supported |  |
| `LinkedHashMultiset` | ✅ Supported |  |
| `LinkedListMultimap` | ✅ Supported |  |
| `ListMultimap` | ✅ Supported | bound as `ArrayListMultimap` |
| `Lists` | ➖ n/a | static utility class |
| `MapDifference` | ➖ n/a | helper or runtime object, not a value |
| `MapMaker` | ➖ n/a | helper or runtime object, not a value |
| `Maps` | ➖ n/a | static utility class |
| `MinMaxPriorityQueue` | ✅ Supported | natural ordering |
| `MoreCollectors` | ➖ n/a | static utility class |
| `Multimap` | ✅ Supported | `a.key=v1,v2` or `a.key[0]=v`; bound as `ArrayListMultimap` |
| `MultimapBuilder` | ➖ n/a | helper or runtime object, not a value |
| `Multimaps` | ➖ n/a | static utility class |
| `Multiset` | ✅ Supported | bound as `LinkedHashMultiset` |
| `Multisets` | ➖ n/a | static utility class |
| `MutableClassToInstanceMap` | ✅ Supported |  |
| `ObjectArrays` | ➖ n/a | static utility class |
| `Ordering` | ➖ n/a | helper or runtime object, not a value |
| `PeekingIterator` | ➖ n/a | helper or runtime object, not a value |
| `Queues` | ➖ n/a | static utility class |
| `Range` | ✅ Supported | `[1..5)` or `lower`/`upper`/`lower-bound-type`/`upper-bound-type` |
| `RangeMap` | ✅ Supported | `a[0].range=[1..5)`, `a[0].value=x`; bound as `TreeRangeMap` |
| `RangeSet` | ✅ Supported | `[1..3],[7..9]` or indexed; bound as `TreeRangeSet` |
| `RowSortedTable` | ✅ Supported | bound as `TreeBasedTable` |
| `SetMultimap` | ✅ Supported | bound as `LinkedHashMultimap` |
| `Sets` | ➖ n/a | static utility class |
| `SortedMapDifference` | ➖ n/a | helper or runtime object, not a value |
| `SortedMultiset` | ✅ Supported | bound as `TreeMultiset` |
| `SortedSetMultimap` | ✅ Supported | bound as `TreeMultimap` |
| `Streams` | ➖ n/a | static utility class |
| `Table` | ✅ Supported | `a.row.column=v`; bound as `HashBasedTable` |
| `Tables` | ➖ n/a | static utility class |
| `TreeBasedTable` | ✅ Supported |  |
| `TreeMultimap` | ✅ Supported |  |
| `TreeMultiset` | ✅ Supported |  |
| `TreeRangeMap` | ✅ Supported |  |
| `TreeRangeSet` | ✅ Supported |  |
| `TreeTraverser` | ➖ n/a | helper or runtime object, not a value |
| `UnmodifiableIterator` | ➖ n/a | helper or runtime object, not a value |
| `UnmodifiableListIterator` | ➖ n/a | helper or runtime object, not a value |

#### `com.google.common.escape`

| Type | Status | Notes |
|---|---|---|
| `ArrayBasedCharEscaper` | ➖ n/a | escaper (behaviour) |
| `ArrayBasedEscaperMap` | ➖ n/a | static utility class |
| `ArrayBasedUnicodeEscaper` | ➖ n/a | escaper (behaviour) |
| `CharEscaper` | ➖ n/a | escaper (behaviour) |
| `CharEscaperBuilder` | ➖ n/a | escaper (behaviour) |
| `Escaper` | ➖ n/a | escaper (behaviour) |
| `Escapers` | ➖ n/a | static utility class |
| `UnicodeEscaper` | ➖ n/a | escaper (behaviour) |

#### `com.google.common.eventbus`

| Type | Status | Notes |
|---|---|---|
| `AllowConcurrentEvents` | ➖ n/a | annotation |
| `AsyncEventBus` | ➖ n/a | runtime event bus |
| `DeadEvent` | ➖ n/a | runtime event bus |
| `EventBus` | ➖ n/a | runtime event bus |
| `Subscribe` | ➖ n/a | annotation |
| `SubscriberExceptionContext` | ➖ n/a | runtime event bus |
| `SubscriberExceptionHandler` | ➖ n/a | runtime event bus |

#### `com.google.common.graph`

| Type | Status | Notes |
|---|---|---|
| `AbstractGraph` | ➖ n/a | graph builder, algorithm or abstract base |
| `AbstractNetwork` | ➖ n/a | graph builder, algorithm or abstract base |
| `AbstractValueGraph` | ➖ n/a | graph builder, algorithm or abstract base |
| `ElementOrder` | ➖ n/a | graph builder, algorithm or abstract base |
| `EndpointPair` | ➖ n/a | graph builder, algorithm or abstract base |
| `Graph` | ✅ Supported | `a.node=succ1,succ2` (directed adjacency map, self-loops allowed); bound as `MutableGraph` |
| `GraphBuilder` | ➖ n/a | graph builder, algorithm or abstract base |
| `Graphs` | ➖ n/a | static utility class |
| `ImmutableGraph` | ✅ Supported |  |
| `ImmutableNetwork` | ⛔ Not supported | edges need identities |
| `ImmutableValueGraph` | ✅ Supported |  |
| `MutableGraph` | ✅ Supported |  |
| `MutableNetwork` | ⛔ Not supported | edges need identities |
| `MutableValueGraph` | ✅ Supported |  |
| `Network` | ⛔ Not supported | edges need identities, which a property tree cannot express |
| `NetworkBuilder` | ➖ n/a | graph builder, algorithm or abstract base |
| `PredecessorsFunction` | ➖ n/a | graph builder, algorithm or abstract base |
| `SuccessorsFunction` | ➖ n/a | graph builder, algorithm or abstract base |
| `Traverser` | ➖ n/a | graph builder, algorithm or abstract base |
| `ValueGraph` | ✅ Supported | `a.node.successor=value`; directed |
| `ValueGraphBuilder` | ➖ n/a | graph builder, algorithm or abstract base |

#### `com.google.common.hash`

| Type | Status | Notes |
|---|---|---|
| `BloomFilter` | ➖ n/a | hashing behaviour or runtime object |
| `Funnel` | ➖ n/a | hashing behaviour or runtime object |
| `Funnels` | ➖ n/a | static utility class |
| `HashCode` | ✅ Supported | hex string |
| `HashFunction` | ➖ n/a | hashing behaviour or runtime object |
| `Hasher` | ➖ n/a | hashing behaviour or runtime object |
| `Hashing` | ➖ n/a | static utility class |
| `HashingInputStream` | ➖ n/a | hashing behaviour or runtime object |
| `HashingOutputStream` | ➖ n/a | hashing behaviour or runtime object |
| `PrimitiveSink` | ➖ n/a | hashing behaviour or runtime object |

#### `com.google.common.html`

| Type | Status | Notes |
|---|---|---|
| `HtmlEscapers` | ➖ n/a | static utility class |

#### `com.google.common.io`

| Type | Status | Notes |
|---|---|---|
| `BaseEncoding` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteArrayDataInput` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteArrayDataOutput` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteProcessor` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteSink` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteSource` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `ByteStreams` | ➖ n/a | static utility class |
| `CharSink` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `CharSource` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `CharStreams` | ➖ n/a | static utility class |
| `Closeables` | ➖ n/a | static utility class |
| `Closer` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `CountingInputStream` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `CountingOutputStream` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `FileBackedOutputStream` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `FileWriteMode` | 🟢 Native | enum; Spring Boot binds enums itself |
| `Files` | ➖ n/a | static utility class |
| `Flushables` | ➖ n/a | static utility class |
| `InsecureRecursiveDeleteException` | ➖ n/a | exception type |
| `LineProcessor` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `LineReader` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `LittleEndianDataInputStream` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `LittleEndianDataOutputStream` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `MoreFiles` | ➖ n/a | static utility class |
| `PatternFilenameFilter` | ➖ n/a | I/O source, stream or helper (use Spring `Resource` for files) |
| `RecursiveDeleteOption` | 🟢 Native | enum; Spring Boot binds enums itself |
| `Resources` | ➖ n/a | static utility class |

#### `com.google.common.math`

| Type | Status | Notes |
|---|---|---|
| `BigDecimalMath` | ➖ n/a | static utility class |
| `BigIntegerMath` | ➖ n/a | static utility class |
| `DoubleMath` | ➖ n/a | static utility class |
| `IntMath` | ➖ n/a | static utility class |
| `LinearTransformation` | ➖ n/a | numeric helper or statistic |
| `LongMath` | ➖ n/a | static utility class |
| `PairedStats` | ⛔ Not supported | a computed statistic, not configuration |
| `PairedStatsAccumulator` | ➖ n/a | numeric helper or statistic |
| `Quantiles` | ➖ n/a | numeric helper or statistic |
| `Stats` | ⛔ Not supported | a computed statistic, not configuration |
| `StatsAccumulator` | ➖ n/a | numeric helper or statistic |

#### `com.google.common.net`

| Type | Status | Notes |
|---|---|---|
| `HostAndPort` | ✅ Supported | `host:port` |
| `HostSpecifier` | ✅ Supported |  |
| `HttpHeaders` | ➖ n/a | static utility class |
| `InetAddresses` | ➖ n/a | static utility class |
| `InternetDomainName` | ✅ Supported |  |
| `MediaType` | ✅ Supported | `application/json; charset=utf-8` |
| `PercentEscaper` | ➖ n/a | helper |
| `UrlEscapers` | ➖ n/a | static utility class |

#### `com.google.common.primitives`

| Type | Status | Notes |
|---|---|---|
| `Booleans` | ➖ n/a | static utility class |
| `Bytes` | ➖ n/a | static utility class |
| `Chars` | ➖ n/a | static utility class |
| `Doubles` | ➖ n/a | static utility class |
| `Floats` | ➖ n/a | static utility class |
| `ImmutableDoubleArray` | ✅ Supported |  |
| `ImmutableIntArray` | ✅ Supported | `1,2,3` or indexed |
| `ImmutableLongArray` | ✅ Supported |  |
| `Ints` | ➖ n/a | static utility class |
| `Longs` | ➖ n/a | static utility class |
| `Primitives` | ➖ n/a | static utility class |
| `Shorts` | ➖ n/a | static utility class |
| `SignedBytes` | ➖ n/a | static utility class |
| `UnsignedBytes` | ➖ n/a | static utility class |
| `UnsignedInteger` | ✅ Supported |  |
| `UnsignedInts` | ➖ n/a | static utility class |
| `UnsignedLong` | ✅ Supported |  |
| `UnsignedLongs` | ➖ n/a | static utility class |

#### `com.google.common.reflect`

| Type | Status | Notes |
|---|---|---|
| `AbstractInvocationHandler` | ➖ n/a | reflection helper |
| `ClassPath` | ➖ n/a | reflection helper |
| `ImmutableTypeToInstanceMap` | ⛔ Not supported | keys are `TypeToken`s |
| `Invokable` | ➖ n/a | reflection helper |
| `MutableTypeToInstanceMap` | ⛔ Not supported | keys are `TypeToken`s |
| `Parameter` | ➖ n/a | reflection helper |
| `Reflection` | ➖ n/a | static utility class |
| `TypeParameter` | ➖ n/a | reflection helper |
| `TypeResolver` | ➖ n/a | reflection helper |
| `TypeToInstanceMap` | ⛔ Not supported | keys are `TypeToken`s |
| `TypeToken` | ➖ n/a | reflection helper |

#### `com.google.common.util.concurrent`

| Type | Status | Notes |
|---|---|---|
| `AbstractExecutionThreadService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AbstractFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AbstractIdleService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AbstractListeningExecutorService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AbstractScheduledService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AbstractService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AsyncCallable` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AsyncFunction` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AtomicDouble` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AtomicDoubleArray` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `AtomicLongMap` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `Atomics` | ➖ n/a | static utility class |
| `Callables` | ➖ n/a | static utility class |
| `ClosingFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `CycleDetectingLockFactory` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ExecutionError` | ➖ n/a | exception type |
| `ExecutionList` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ExecutionSequencer` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `FakeTimeLimiter` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `FluentFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ForwardingBlockingDeque` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingBlockingQueue` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingExecutorService` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingFuture` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingListenableFuture` | ➖ n/a | decorator base class for your own implementations |
| `ForwardingListeningExecutorService` | ➖ n/a | decorator base class for your own implementations |
| `FutureCallback` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `Futures` | ➖ n/a | static utility class |
| `JdkFutureAdapters` | ➖ n/a | static utility class |
| `ListenableFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ListenableFutureTask` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ListenableScheduledFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ListeningExecutorService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ListeningScheduledExecutorService` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `Monitor` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `MoreExecutors` | ➖ n/a | static utility class |
| `RateLimiter` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `Runnables` | ➖ n/a | static utility class |
| `Service` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ServiceManager` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `SettableFuture` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `SimpleTimeLimiter` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `Striped` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `ThreadFactoryBuilder` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `TimeLimiter` | ➖ n/a | runtime concurrency object (executor, future, limiter, ...) |
| `UncaughtExceptionHandlers` | ➖ n/a | static utility class |
| `UncheckedExecutionException` | ➖ n/a | exception type |
| `UncheckedTimeoutException` | ➖ n/a | exception type |
| `Uninterruptibles` | ➖ n/a | static utility class |

#### `com.google.common.xml`

| Type | Status | Notes |
|---|---|---|
| `XmlEscapers` | ➖ n/a | static utility class |

## Building

Requires JDK 17+ and Maven.

```
mvn verify
```

## License

Apache License 2.0, see [LICENSE](LICENSE).
