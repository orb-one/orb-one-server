package com.orbone.server.auth.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orbone.server.auth.dto.LoginRequest;

@RestController
@RequestMapping("/auth")
public class AuthController {
	
	@PostMapping("/login")
    public String login(@RequestBody LoginRequest request) {

        return "login success : " + request.getEmail();
    }
}
