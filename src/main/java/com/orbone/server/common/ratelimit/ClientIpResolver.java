package com.orbone.server.common.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ClientIpResolver {

  private static final String UNKNOWN_ADDRESS = "unknown";

  private final RateLimitProperties.ClientIp properties;

  public ClientIpResolver(RateLimitProperties properties) {
    this.properties = properties.clientIp();
  }

  public String resolve(HttpServletRequest request) {
    if (properties.trustForwardedHeaders()) {
      String forwardedAddress = firstAddress(request.getHeader(properties.forwardedHeader()));
      if (isIpLiteral(forwardedAddress)) {
        return forwardedAddress;
      }
    }

    String remoteAddress = request.getRemoteAddr();
    return StringUtils.hasText(remoteAddress) ? remoteAddress.trim() : UNKNOWN_ADDRESS;
  }

  private String firstAddress(String headerValue) {
    if (!StringUtils.hasText(headerValue)) {
      return null;
    }
    return headerValue.split(",", 2)[0].trim();
  }

  private boolean isIpLiteral(String value) {
    if (!StringUtils.hasText(value) || value.length() > 45) {
      return false;
    }
    return value.indexOf(':') >= 0 ? isIpv6Literal(value) : isIpv4Literal(value);
  }

  private boolean isIpv4Literal(String value) {
    String[] octets = value.split("\\.", -1);
    if (octets.length != 4) {
      return false;
    }
    for (String octet : octets) {
      if (octet.isEmpty() || octet.length() > 3 || !octet.chars().allMatch(Character::isDigit)) {
        return false;
      }
      if (Integer.parseInt(octet) > 255) {
        return false;
      }
    }
    return true;
  }

  private boolean isIpv6Literal(String value) {
    if (!value
        .chars()
        .allMatch(character -> Character.digit(character, 16) >= 0 || character == ':')) {
      return false;
    }
    try {
      InetAddress address = InetAddress.getByName(value);
      return address instanceof Inet6Address;
    } catch (UnknownHostException exception) {
      return false;
    }
  }
}
