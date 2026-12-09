package br.infnet.comunicazap.controller.dto;

import br.infnet.comunicazap.model.Usuario;

import java.time.LocalDateTime;

public record LoginResponse(String token, LocalDateTime expiraEm, Usuario usuario) {
}
