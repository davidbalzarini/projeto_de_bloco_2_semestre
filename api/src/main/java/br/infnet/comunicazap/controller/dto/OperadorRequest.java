package br.infnet.comunicazap.controller.dto;

public record OperadorRequest(String nome, String login, String senha, Boolean ativo) {
}
