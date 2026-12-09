package br.infnet.comunicazap.mensageria;

import br.infnet.comunicazap.model.enums.StatusEnvio;

/** Quem trata os eventos vindos da API de mensageria (callbacks de status e mensagens recebidas). */
public interface OuvinteMensageria {

    void aoReceberStatus(String idExterno, StatusEnvio status, String detalhe);

    void aoReceberMensagem(String remetente, String texto);
}
