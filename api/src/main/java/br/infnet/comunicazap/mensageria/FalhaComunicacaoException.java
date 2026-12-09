package br.infnet.comunicazap.mensageria;

/** A API de mensageria não respondeu ou recusou a chamada (UC10 FA1: gera nova tentativa). */
public class FalhaComunicacaoException extends RuntimeException {
    public FalhaComunicacaoException(String mensagem) {
        super(mensagem);
    }

    public FalhaComunicacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
