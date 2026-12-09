package br.infnet.comunicazap.controller.dto;

/** O CLI lê o arquivo local e manda o conteúdo do CSV como texto. */
public record ImportacaoRequest(String nomeArquivo, String conteudo) {
}
