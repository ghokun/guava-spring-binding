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
    switch (type.getSimpleName()) {
      case "HostAndPort":
        return HostAndPort.fromString(text);
      case "HostSpecifier":
        try {
          return HostSpecifier.from(text);
        } catch (ParseException ex) {
          throw new IllegalArgumentException(ex.getMessage(), ex);
        }
      case "InternetDomainName":
        return InternetDomainName.from(text);
      case "MediaType":
        return MediaType.parse(text);
      default:
        throw GuavaFamily.unsupported(type);
    }
  }
}
