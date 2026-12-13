package dev.gokhun.guava.spring.binding;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Binds one Guava type in a fresh JVM; run by {@link LazyLoadingTest}, which inspects the loaded classes. */
public final class LazyLoadingProbe {

  @ConfigurationProperties("p")
  record ListProps(ImmutableList<String> list) {}

  @ConfigurationProperties("p")
  record MultimapProps(ImmutableListMultimap<String, Integer> multimap) {}

  @EnableConfigurationProperties(ListProps.class)
  static class ListConfig {}

  @EnableConfigurationProperties(MultimapProps.class)
  static class MultimapConfig {}

  public static void main(String[] args) {
    String scenario = args[0];
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(GuavaBindingAutoConfiguration.class))
        .withUserConfiguration(scenario.equals("list") ? ListConfig.class : MultimapConfig.class)
        .withPropertyValues(scenario.equals("list") ? "p.list=a,b" : "p.multimap.k=1,2")
        .run(
            ctx -> {
              if (ctx.getStartupFailure() != null) {
                ctx.getStartupFailure().printStackTrace(System.out);
                System.exit(1);
              }
              System.out.println(
                  "PROBE-OK "
                      + (scenario.equals("list")
                          ? ctx.getBean(ListProps.class).list()
                          : ctx.getBean(MultimapProps.class).multimap()));
            });
  }

  private LazyLoadingProbe() {}
}
