package dev.gokhun.guava.spring.binding;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindHandlerAdvisor;
import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.converter.GenericConverter;

/**
 * Auto-configuration that lets {@code @ConfigurationProperties} bind to Guava types.
 *
 * <p>Registers three kinds of pieces, see {@link GuavaBindHandler} for how they fit together:
 *
 * <ul>
 *   <li>converters from the binder's intermediate {@code List}, {@code Map} or {@code String} to
 *       the declared Guava type ({@code guavaCollectionConverter}, {@code guavaMapConverter},
 *       {@code guavaScalarConverter}, {@code guavaRangeConverter});
 *   <li>a pass-through converter for values the bind handler already built
 *       ({@code guavaDelegateConverter});
 *   <li>the {@link ConfigurationPropertiesBindHandlerAdvisor} that installs the bind handler
 *       ({@code guavaBindHandlerAdvisor}).
 * </ul>
 *
 * <p>Guava classes are loaded lazily: this class and the converters reference none, and the
 * classes for a group of types (graphs, multimaps, ...) are loaded only when a type of that group is
 * bound. The configuration is skipped altogether when Guava is not on the classpath.
 *
 * <p>Disable everything with {@code guava.spring.binding.enabled=false}, exclude this class, or
 * replace an individual piece by declaring a bean with the same name (every bean here is
 * {@code @ConditionalOnMissingBean} by name).
 */
@AutoConfiguration
@ConditionalOnClass(name = "com.google.common.collect.ImmutableList")
@ConditionalOnProperty(
    prefix = "guava.spring.binding",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true)
public class GuavaBindingAutoConfiguration {

  // Beans annotated with @ConfigurationPropertiesBinding must be static, see its javadoc.
  @Bean
  @ConfigurationPropertiesBinding
  @ConditionalOnMissingBean(name = "guavaCollectionConverter")
  static GenericConverter guavaCollectionConverter() {
    return new GuavaCollectionConverter();
  }

  @Bean
  @ConfigurationPropertiesBinding
  @ConditionalOnMissingBean(name = "guavaMapConverter")
  static GenericConverter guavaMapConverter() {
    return new GuavaMapConverter();
  }

  @Bean
  @ConfigurationPropertiesBinding
  @ConditionalOnMissingBean(name = "guavaScalarConverter")
  static GenericConverter guavaScalarConverter() {
    return new GuavaScalarConverter();
  }

  @Bean
  @ConfigurationPropertiesBinding
  @ConditionalOnMissingBean(name = "guavaRangeConverter")
  static GenericConverter guavaRangeConverter() {
    return new GuavaRangeConverter();
  }

  @Bean
  @ConfigurationPropertiesBinding
  @ConditionalOnMissingBean(name = "guavaDelegateConverter")
  static GenericConverter guavaDelegateConverter() {
    return new GuavaDelegateConverter();
  }

  @Bean
  @ConditionalOnMissingBean(name = "guavaBindHandlerAdvisor")
  ConfigurationPropertiesBindHandlerAdvisor guavaBindHandlerAdvisor() {
    return GuavaBindHandler::new;
  }
}
