package br.infnet.comunicazap.model.exception;

/** Lançada quando uma regra de negócio documentada é violada (fluxos alternativos dos casos de uso). */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
