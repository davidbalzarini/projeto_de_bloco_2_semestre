package br.infnet.comunicazap.controller.dto;

import br.infnet.comunicazap.model.Contato;

import java.util.List;

public record SegmentacaoResponse(int totalContatos, List<Contato> contatos) {
}
