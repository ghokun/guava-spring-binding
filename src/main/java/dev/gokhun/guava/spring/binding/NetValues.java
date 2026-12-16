package dev.gokhun.guava.spring.binding;

import com.google.common.net.HostAndPort;
import com.google.common.net.HostSpecifier;
import com.google.common.net.InternetDomainName;
import com.google.common.net.MediaType;
import java.text.ParseException;
import org.springframework.core.ResolvableType;

/** {@code HostAndPort}, {@code HostSpecifier}, {@code InternetDomainName}, {@code MediaType}. */
final class NetValues implements GuavaFamily {

  @Override
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    String text = (String) source;
    switch (type.getName()) {
      case GuavaNames.HOST_AND_PORT:
        return HostAndPort.fromString(text);
      case GuavaNames.HOST_SPECIFIER:
        try {
          return HostSpecifier.from(text);
        } catch (ParseException ex) {
          throw new IllegalArgumentException(ex.getMessage(), ex);
        }
      case GuavaNames.INTERNET_DOMAIN_NAME:
        return InternetDomainName.from(text);
      case GuavaNames.MEDIA_TYPE:
        return MediaType.parse(text);
      default:
        throw GuavaFamily.unsupported(type);
    }
  }
}
