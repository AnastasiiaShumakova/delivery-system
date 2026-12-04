package org.example.application;

import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
}