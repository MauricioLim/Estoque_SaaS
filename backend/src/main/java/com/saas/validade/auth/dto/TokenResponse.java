package com.saas.validade.auth.dto;

public record TokenResponse(String token, String tipo, long expiraEmSegundos) {
}
