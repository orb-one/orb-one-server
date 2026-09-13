package com.orbone.server.auth.captcha;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record TurnstileResponse(
    boolean success,
    String hostname,
    String action,
    @JsonProperty("error-codes") List<String> errorCodes) {}
