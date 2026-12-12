package dev.gokhun.guava.spring.binding;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindHandlerAdvisor;
import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.converter.GenericConverter;

/**
 * Auto-configuration that lets {@code @ConfigurationProperties} bind to Guava types.
 *
 * <p>Disable with {@code guava.spring.binding.enabled=false}, or replace an individual piece by
 * declaring a bean with the same name (every bean here is {@code @ConditionalOnMissingBean} by name).
 */
@AutoConfiguration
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
