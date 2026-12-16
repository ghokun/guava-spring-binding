package dev.gokhun.guava.spring.binding;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class GuavaNamesTest {

  @Test
  void everyNameIsAGuavaClassThatIsRegistered() throws Exception {
    Field[] fields =
        Arrays.stream(GuavaNames.class.getDeclaredFields())
            .filter(f -> Modifier.isStatic(f.getModifiers()) && !f.isSynthetic())
            .toArray(Field[]::new);
    assertThat(fields).isNotEmpty();
    for (Field field : fields) {
      String name = (String) field.get(null);
      assertThat(GuavaTypes.group(Class.forName(name))).as(name).isNotNull();
    }
  }
}
