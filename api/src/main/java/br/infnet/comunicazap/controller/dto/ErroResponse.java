package br.infnet.comunicazap.controller.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Formato único de erro da API: {"erro": "mensagem"} (e o id do contato existente, no 409). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(String erro, Integer contatoExistenteId) {

    public ErroResponse(String erro) {
        this(erro, null);
    }
}
