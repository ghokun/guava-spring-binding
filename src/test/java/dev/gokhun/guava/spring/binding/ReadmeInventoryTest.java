package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Keeps the README's list of supported types in sync with what the code registers. */
class ReadmeInventoryTest {

  private static Set<String> registered() {
    Set<String> names = new TreeSet<>();
    GuavaTypes.COLLECTIONS.keySet().forEach(c -> names.add(c.getSimpleName()));
    GuavaTypes.MAPS.keySet().forEach(c -> names.add(c.getSimpleName()));
    GuavaDelegates.DELEGATES.keySet().forEach(c -> names.add(c.getSimpleName()));
    GuavaScalarConverter.PARSERS.keySet().forEach(c -> names.add(c.getSimpleName()));
    return names;
  }

  private static Set<String> documented() throws IOException {
    List<String> lines = Files.readAllLines(Path.of("README.md"));
    Pattern row = Pattern.compile("^\\| `([A-Za-z]+)` \\| ✅ Supported \\|");
    Set<String> names = new TreeSet<>();
    for (String line : lines) {
      Matcher m = row.matcher(line);
      if (m.find()) {
        names.add(m.group(1));
      }
    }
    return names;
  }

  @Test
  void everySupportedTypeInTheReadmeIsRegistered() throws IOException {
    assertThat(registered()).containsAll(documented());
  }

  @Test
  void everyRegisteredTypeIsListedInTheReadme() throws IOException {
    // RangeSpec/Range string parsing is covered by the Range row; the intermediate records are internal.
    assertThat(documented()).containsAll(registered());
  }
}
