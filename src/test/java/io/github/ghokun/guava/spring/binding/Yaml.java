package io.github.ghokun.guava.spring.binding;

import java.io.IOException;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.env.PropertySource;

/** Test helper that loads inline YAML into an {@link ApplicationContextRunner}. */
final class Yaml {

  static ApplicationContextRunner with(ApplicationContextRunner runner, String yaml) {
    return runner.withInitializer(
        ctx -> {
          try {
            for (PropertySource<?> ps :
                new YamlPropertySourceLoader()
                    .load("test-yaml", new ByteArrayResource(yaml.getBytes()))) {
              ctx.getEnvironment().getPropertySources().addFirst(ps);
            }
          } catch (IOException e) {
            throw new IllegalStateException(e);
          }
        });
  }

  private Yaml() {}
}
