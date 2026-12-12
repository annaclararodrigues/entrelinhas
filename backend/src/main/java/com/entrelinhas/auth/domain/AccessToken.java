package com.entrelinhas.auth.domain;

public record AccessToken(String value, long expiresInSeconds) {
}
