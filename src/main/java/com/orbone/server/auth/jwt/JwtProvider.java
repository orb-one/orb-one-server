package com.orbone.server.auth.jwt;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtProvider {
	/*
	 * TODO: 해당 키는 application으로 이동 예정 (현재는 테스트)
	 */
	private final String secretKey =
            "orbone-secret-key-orbone-secret-key";
	
	
	/*
	 * 토큰 유효성 검사
	 */
    public boolean validateToken(String token)  {
    	try {

            Key key = Keys.hmacShaKeyFor(
                    secretKey.getBytes(StandardCharsets.UTF_8));

            Jwts.parser()
                    .verifyWith((SecretKey) key)
                    .build()
                    .parseSignedClaims(token);

            return true;

        } catch (Exception e) {

            return false;
        }
    }
    
    /*
     * JWT 안에 저장된 email 꺼내기
     */
    public String getEmail(String token) {
    	Key key = Keys.hmacShaKeyFor(
                secretKey.getBytes(StandardCharsets.UTF_8));

        return Jwts.parser()
                .verifyWith((SecretKey) key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public String createToken(String email) {

        Key key = Keys.hmacShaKeyFor(
                secretKey.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + 1000 * 60 * 60)
                )
                .signWith(key)
                .compact();
    }
    

    
    
}
