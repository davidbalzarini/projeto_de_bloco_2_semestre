package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.StatusEnvio;

import java.time.LocalDateTime;

/** C10 · Cada notificação de status recebida da API, formando a linha do tempo do envio (UC11, UC04). */
public class EventoStatus {

    private int id;
    private final int envioId;
    private final StatusEnvio status;
    private final LocalDateTime dataHora;
    private final String detalhe;

    public EventoStatus(int id, int envioId, StatusEnvio status, LocalDateTime dataHora, String detalhe) {
        this.id = id;
        this.envioId = envioId;
        this.status = status;
        this.dataHora = dataHora;
        this.detalhe = detalhe == null ? "" : detalhe;
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public int getEnvioId() { return envioId; }
    public StatusEnvio getStatus() { return status; }
    public LocalDateTime getDataHora() { return dataHora; }
    public String getDetalhe() { return detalhe; }
}
