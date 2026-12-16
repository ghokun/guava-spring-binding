package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A consumer must only pay for the Guava types it binds. Each test starts a fresh JVM (this JVM has
 * already loaded whatever the other tests used), binds one type, and inspects which classes the JVM
 * loaded.
 */
class LazyLoadingTest {

  private static final Pattern LOADED = Pattern.compile("\\] ([A-Za-z0-9_.$]+) source:");

  private static Set<String> loadedClasses(String scenario) throws IOException, InterruptedException {
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    Process process =
        new ProcessBuilder(
                java,
                "-Xlog:class+load:stdout",
                "-cp",
                System.getProperty("java.class.path"),
                LazyLoadingProbe.class.getName(),
                scenario)
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertThat(process.waitFor(2, TimeUnit.MINUTES)).isTrue();
    assertThat(output).contains("PROBE-OK");
    Set<String> classes = new TreeSet<>();
    Matcher m = LOADED.matcher(output);
    while (m.find()) {
      classes.add(m.group(1));
    }
    return classes;
  }

  private static List<String> matching(Set<String> classes, String regex) {
    return classes.stream().filter(c -> c.matches(regex)).toList();
  }

  private static final String OTHER_GUAVA_PACKAGES = "com\\.google\\.common\\.(graph|net|hash|primitives)\\..*";
  private static final String OTHER_FAMILIES =
      "dev\\.gokhun\\.guava\\.spring\\.binding\\.(Multisets|PriorityQueues|ImmutableMaps|BiMaps|"
          + "ClassToInstanceMaps|Multimaps|Tables|Ranges|Graphs|PrimitiveArrays|GuavaOptionals|"
          + "NetValues|HashValues|UnsignedValues)";

  @Test
  void bindingAnImmutableListLoadsNothingElseFromGuava() throws Exception {
    Set<String> classes = loadedClasses("list");
    assertThat(classes).contains("dev.gokhun.guava.spring.binding.ImmutableCollections");
    assertThat(classes).doesNotContain("dev.gokhun.guava.spring.binding.GuavaNames");
    assertThat(matching(classes, OTHER_GUAVA_PACKAGES)).isEmpty();
    assertThat(matching(classes, OTHER_FAMILIES)).isEmpty();
    assertThat(matching(classes, "com\\.google\\.common\\.collect\\.(.*Multimap|.*Table|.*Range.*|.*BiMap|"
            + "MinMaxPriorityQueue|.*Multiset)"))
        .isEmpty();
  }

  @Test
  void bindingAMultimapLoadsOnlyTheMultimapFamily() throws Exception {
    Set<String> classes = loadedClasses("multimap");
    assertThat(classes).contains("dev.gokhun.guava.spring.binding.Multimaps");
    assertThat(classes).doesNotContain("dev.gokhun.guava.spring.binding.GuavaNames");
    assertThat(matching(classes, OTHER_GUAVA_PACKAGES)).isEmpty();
    assertThat(matching(classes, OTHER_FAMILIES.replace("Multimaps|", ""))).isEmpty();
    assertThat(matching(classes, "dev\\.gokhun\\.guava\\.spring\\.binding\\.ImmutableCollections")).isEmpty();
  }
}
