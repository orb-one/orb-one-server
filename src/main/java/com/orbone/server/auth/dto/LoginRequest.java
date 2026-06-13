package com.orbone.server.auth.dto;

public class LoginRequest {

    private String email;
    private String password;
    private String nickName;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getNickName() {
    	return nickName;
    }
    
    public void setNickName(String nickName) {
    	this.nickName = nickName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}