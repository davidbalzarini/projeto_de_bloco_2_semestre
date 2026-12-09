package br.infnet.comunicazap.controller.dto;

/** Mensagem de teste do WhatsApp (UC14) e mensagem recebida no modo simulado (UC15). */
public record MensagemRequest(String telefone, String texto) {
}
