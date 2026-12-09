package br.infnet.comunicazap.mensageria;

import java.util.Optional;

/**
 * C14 · «interface» Fronteira com a API de Mensageria WhatsApp (UC10, UC11, UC14).
 * Isola o sistema do fornecedor: hoje o WAHA, amanhã a Cloud API oficial, sem mexer nos Services.
 */
public interface ServicoMensageria {

    /** Nome da implementação (exibido no status). */
    String nome();

    StatusConexao statusConexao();

    /** Número conectado (ex.: 5521999999999), ou null se não houver sessão ativa. */
    String numeroConectado();

    /** UC14: cria/inicia a sessão; em seguida o WhatsApp pede a leitura do QR code. */
    void conectar();

    /** Valor do QR code a ser lido no celular (texto), ou null se não houver QR pendente. */
    String qrCode();

    /** Mesmo QR code como imagem PNG. */
    byte[] qrCodePng();

    void desconectar();

    /**
     * Confere se o telefone tem WhatsApp e devolve o identificador de chat a usar no envio.
     * Vazio quando o número não tem WhatsApp.
     */
    Optional<String> resolverDestino(String telefone);

    /**
     * UC10 passo 3: envia o texto e devolve o identificador externo da mensagem.
     * Lança FalhaComunicacaoException quando a API não responde (é feita nova tentativa).
     */
    String enviar(String destino, String texto);

    /** Converte o remetente de uma mensagem recebida (chatId ou LID) em telefone, quando possível. */
    Optional<String> telefoneDoRemetente(String remetente);

    /** Implementações que geram eventos internamente (simulador) avisam este ouvinte. */
    default void registrarOuvinte(OuvinteMensageria ouvinte) {
    }
}
