package com.orbone.server.common.error;

import java.util.UUID;

public final class RequestIdContext {

  private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();

  private RequestIdContext() {}

  public static String getOrCreate() {
    String requestId = REQUEST_ID.get();
    if (requestId == null) {
      requestId = UUID.randomUUID().toString();
      REQUEST_ID.set(requestId);
    }
    return requestId;
  }

  public static void set(String requestId) {
    REQUEST_ID.set(requestId);
  }

  public static void clear() {
    REQUEST_ID.remove();
  }
}
