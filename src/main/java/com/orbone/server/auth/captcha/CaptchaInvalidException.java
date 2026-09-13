package com.orbone.server.auth.captcha;

public class CaptchaInvalidException extends RuntimeException {

  public CaptchaInvalidException() {
    super("CAPTCHA validation failed");
  }
}
