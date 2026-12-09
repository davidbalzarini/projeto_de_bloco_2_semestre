package br.infnet.comunicazap.controller.dto;

import java.util.List;

/** Corpo de POST e PUT /api/contatos. Em PUT, campos nulos ou vazios mantêm o valor atual. */
public record ContatoRequest(String nomeCompleto, String telefone, List<Integer> categoriaIds, String regiao,
                             Boolean ativo, Boolean optOut) {
}
