package br.infnet.comunicazap.controller.dto;

import java.time.LocalDateTime;

public record CampanhaRequest(String nome, Integer templateId, Integer categoriaId, String regiao,
                              LocalDateTime dataHoraAgendada, Integer intervaloSegundos) {
}
