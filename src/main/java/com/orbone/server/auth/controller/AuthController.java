package com.orbone.server.auth.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orbone.server.auth.dto.LoginRequest;
import com.orbone.server.auth.jwt.JwtProvider;

@RestController
@RequestMapping("/auth")
public class AuthController {
	
	/*
	 * Swagger 확인용
	 */
	@PostMapping("/login")
    public String login(@RequestBody LoginRequest request) {

        return "login success : " + request.getEmail();
    }
	
	/*
	 * 테스트용
	 */
	@GetMapping("/token")
	public String token() {

	    JwtProvider jwtProvider = new JwtProvider();

	    return jwtProvider.createToken("test@test.com");
	}
	/*
	 * 테스트용
	 */
	@GetMapping("/test")
	public String test() {
	    return "success";
	}
}
