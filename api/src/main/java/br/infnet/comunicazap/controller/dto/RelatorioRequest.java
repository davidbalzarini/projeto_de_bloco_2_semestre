package br.infnet.comunicazap.controller.dto;

import java.time.LocalDate;

public record RelatorioRequest(LocalDate inicio, LocalDate fim) {
}
