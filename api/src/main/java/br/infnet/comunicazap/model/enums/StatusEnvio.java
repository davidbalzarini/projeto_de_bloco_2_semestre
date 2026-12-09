package br.infnet.comunicazap.model.enums;

/**
 * Situação de cada mensagem (RF04, UC11).
 * A ordem define a progressão: um status só avança (ENVIADO -> ENTREGUE -> LIDO).
 */
public enum StatusEnvio {
    PENDENTE(0), ENVIADO(1), ENTREGUE(2), LIDO(3), FALHA(-1);

    private final int nivel;

    StatusEnvio(int nivel) {
        this.nivel = nivel;
    }

    public int getNivel() {
        return nivel;
    }

    /** Converte o código "ack" da API de mensageria (WAHA) em status do sistema. */
    public static StatusEnvio deAck(int ack) {
        return switch (ack) {
            case -1 -> FALHA;
            case 0 -> PENDENTE;
            case 1 -> ENVIADO;
            case 2 -> ENTREGUE;
            default -> LIDO; // 3 = READ, 4 = PLAYED
        };
    }
}
