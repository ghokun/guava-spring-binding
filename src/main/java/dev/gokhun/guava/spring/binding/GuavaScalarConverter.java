package dev.gokhun.guava.spring.binding;

import com.google.common.cache.CacheBuilderSpec;
import com.google.common.hash.HashCode;
import com.google.common.net.HostAndPort;
import com.google.common.net.HostSpecifier;
import com.google.common.net.InternetDomainName;
import com.google.common.net.MediaType;
import com.google.common.primitives.UnsignedInteger;
import com.google.common.primitives.UnsignedLong;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/** Converts a single {@code String} property value to a Guava value type. */
final class GuavaScalarConverter implements ConditionalGenericConverter {

  static final Map<Class<?>, Function<String, Object>> PARSERS = new LinkedHashMap<>();

  static {
    PARSERS.put(HostAndPort.class, HostAndPort::fromString);
    PARSERS.put(
        HostSpecifier.class,
        text -> {
          try {
            return HostSpecifier.from(text);
          } catch (java.text.ParseException ex) {
            throw new IllegalArgumentException(ex.getMessage(), ex);
          }
        });
    PARSERS.put(InternetDomainName.class, InternetDomainName::from);
    PARSERS.put(MediaType.class, MediaType::parse);
    PARSERS.put(HashCode.class, HashCode::fromString);
    PARSERS.put(UnsignedInteger.class, UnsignedInteger::valueOf);
    PARSERS.put(UnsignedLong.class, UnsignedLong::valueOf);
    PARSERS.put(CacheBuilderSpec.class, CacheBuilderSpec::parse);
  }

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    Set<ConvertiblePair> pairs = new LinkedHashSet<>();
    PARSERS.keySet().forEach(t -> pairs.add(new ConvertiblePair(String.class, t)));
    return pairs;
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return PARSERS.containsKey(targetType.getType());
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    String text = ((String) source).trim();
    if (text.isEmpty()) {
      return null;
    }
    Class<?> type = targetType.getType();
    try {
      return PARSERS.get(type).apply(text);
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Cannot parse '" + text + "' as " + type.getSimpleName() + ": " + ex.getMessage(), ex);
    }
  }
}
