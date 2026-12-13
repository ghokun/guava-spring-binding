package dev.gokhun.guava.spring.binding;

import com.google.common.collect.BoundType;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Parses the string form of a Guava range, as printed by {@code Range.toString()}: {@code [1..5)},
 * {@code (1..5]}, {@code [1..+∞)}, {@code (-∞..5]}, {@code (-∞..+∞)}; {@code ..} may also be
 * written {@code ...}. Endpoints are converted to the range's declared endpoint type.
 *
 * <p>Produces a {@code Range} when that is the target (for example a {@code @DefaultValue} on a
 * {@code Range} parameter), and a {@link RangeSpec} when the target is the intermediate shape that
 * {@link GuavaBindHandler} binds {@code Range}, {@code RangeSet} and {@code RangeMap} properties as.
 * Registered for {@code (String, Object)} and matched by class name, see
 * {@link GuavaCollectionConverter}.
 */
final class GuavaRangeConverter implements ConditionalGenericConverter {

  private static final Pattern RANGE =
      Pattern.compile("^([\\[(])\\s*(.*?)\\s*\\.\\.\\.?\\s*(.*?)\\s*([\\])])$");

  private static final String RANGE_TYPE = "com.google.common.collect.Range";

  @Override
  public Set<ConvertiblePair> getConvertibleTypes() {
    return Set.of(new ConvertiblePair(String.class, Object.class));
  }

  @Override
  public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
    return targetType.getType() == RangeSpec.class || RANGE_TYPE.equals(targetType.getType().getName());
  }

  @Override
  public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
    if (source == null) {
      return null;
    }
    String text = ((String) source).trim();
    Matcher m = RANGE.matcher(text);
    if (!m.matches()) {
      throw new IllegalArgumentException(
          "Invalid range '" + text + "', expected e.g. [1..5), (1..5], [1..+∞) or (-∞..5]");
    }
    TypeDescriptor endpoint =
        new TypeDescriptor(targetType.getResolvableType().getGeneric(0), null, null);
    Object lower = endpoint(m.group(2), endpoint);
    Object upper = endpoint(m.group(3), endpoint);
    RangeSpec<?> spec =
        new RangeSpec<>(
            (Comparable<?>) lower,
            (Comparable<?>) upper,
            "[".equals(m.group(1)) ? BoundType.CLOSED : BoundType.OPEN,
            "]".equals(m.group(4)) ? BoundType.CLOSED : BoundType.OPEN);
    return RANGE_TYPE.equals(targetType.getType().getName()) ? spec.toRange() : spec;
  }

  private static Object endpoint(String text, TypeDescriptor type) {
    if (text.isEmpty() || text.equals("-∞") || text.equals("+∞") || text.equals("∞")) {
      return null;
    }
    return ApplicationConversionService.getSharedInstance()
        .convert(text, TypeDescriptor.valueOf(String.class), type);
  }
}
