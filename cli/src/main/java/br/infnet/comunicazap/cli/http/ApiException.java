package br.infnet.comunicazap.cli.http;

import java.util.Map;

/** Erro devolvido pela API REST (corpo {"erro": "..."}). */
public class ApiException extends RuntimeException {
    private final int status;
    private final Map<String, Object> corpo;

    public ApiException(int status, String mensagem, Map<String, Object> corpo) {
        super(mensagem);
        this.status = status;
        this.corpo = corpo;
    }

    public int getStatus() {
        return status;
    }

    public Map<String, Object> getCorpo() {
        return corpo;
    }
}
