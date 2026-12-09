package br.infnet.comunicazap.controller.dto;

/** Corpo de POST /api/auth/login. */
public record LoginRequest(String login, String senha) {
}
