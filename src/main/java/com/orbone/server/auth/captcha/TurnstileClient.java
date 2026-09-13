package com.orbone.server.auth.captcha;

interface TurnstileClient {

  TurnstileResponse verify(String token, String remoteIp);
}
