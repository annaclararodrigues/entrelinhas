package com.entrelinhas.auth;

public record AccessToken(String value, long expiresInSeconds) {
}
