package br.infnet.comunicazap.model.exception;

/** O usuário não está autenticado (401) ou o perfil não tem permissão (403). */
public class AcessoNegadoException extends RuntimeException {
    private final boolean naoAutenticado;

    public AcessoNegadoException(String mensagem, boolean naoAutenticado) {
        super(mensagem);
        this.naoAutenticado = naoAutenticado;
    }

    public boolean isNaoAutenticado() {
        return naoAutenticado;
    }
}
