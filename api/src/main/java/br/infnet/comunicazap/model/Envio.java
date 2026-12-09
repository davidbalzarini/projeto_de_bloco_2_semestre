package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.StatusEnvio;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

/**
 * C09 · Mensagem individual de uma campanha para um contato (RF04, UC04, UC10, UC11).
 * TP4 (MR04): política de reenvio com até 3 tentativas e espera crescente.
 */
public class Envio {

    public static final int MAX_TENTATIVAS = 3;

    private int id;
    private final int campanhaId;
    private final int contatoId;
    private final String conteudo;
    private StatusEnvio status;
    private String idExterno;
    private int tentativas;
    private LocalDateTime dataHoraEnvio;
    private LocalDateTime proximaTentativa;
    private String detalhe;

    public Envio(int id, int campanhaId, int contatoId, String conteudo, StatusEnvio status, String idExterno,
                 int tentativas, LocalDateTime dataHoraEnvio, LocalDateTime proximaTentativa, String detalhe) {
        this.id = id;
        this.campanhaId = campanhaId;
        this.contatoId = contatoId;
        this.conteudo = conteudo;
        this.status = status;
        this.idExterno = idExterno;
        this.tentativas = tentativas;
        this.dataHoraEnvio = dataHoraEnvio;
        this.proximaTentativa = proximaTentativa;
        this.detalhe = detalhe;
    }

    public static Envio novo(int campanhaId, int contatoId, String conteudo) {
        return new Envio(0, campanhaId, contatoId, conteudo, StatusEnvio.PENDENTE, null, 0, null, null, null);
    }

    public boolean prontoParaEnviar(LocalDateTime agora) {
        return status == StatusEnvio.PENDENTE && (proximaTentativa == null || !agora.isBefore(proximaTentativa));
    }

    /** UC10 passo 4: a API aceitou a mensagem. */
    public void registrarEnvio(String idExterno, LocalDateTime agora) {
        this.tentativas++;
        this.idExterno = idExterno;
        this.dataHoraEnvio = agora;
        this.proximaTentativa = null;
        this.detalhe = null;
        atualizarStatus(StatusEnvio.ENVIADO);
    }

    /** UC10 FA1: falha de comunicação; agenda nova tentativa ou desiste após o limite. */
    public void registrarFalhaComunicacao(String motivo, LocalDateTime agora) {
        this.tentativas++;
        this.dataHoraEnvio = agora;
        this.detalhe = motivo;
        if (tentativas >= MAX_TENTATIVAS) {
            this.proximaTentativa = null;
            this.status = StatusEnvio.FALHA;
        } else {
            this.proximaTentativa = agora.plusMinutes(tentativas);
        }
    }

    /** Falha definitiva (ex.: número sem WhatsApp, contato descadastrado). */
    public void registrarFalhaDefinitiva(String motivo, LocalDateTime agora) {
        this.dataHoraEnvio = agora;
        this.detalhe = motivo;
        this.proximaTentativa = null;
        this.status = StatusEnvio.FALHA;
    }

    /**
     * UC11: aplica o status notificado pela API. O status só avança (um "entregue" atrasado
     * não desfaz um "lido"). Devolve true quando houve mudança.
     */
    public boolean atualizarStatus(StatusEnvio novo) {
        if (novo == null || novo == StatusEnvio.PENDENTE || novo == status) return false;
        if (novo == StatusEnvio.FALHA) {
            if (status == StatusEnvio.ENTREGUE || status == StatusEnvio.LIDO) return false;
            status = StatusEnvio.FALHA;
            return true;
        }
        if (status == StatusEnvio.FALHA || novo.getNivel() > status.getNivel()) {
            status = novo;
            return true;
        }
        return false;
    }

    /** Chave da mensagem no WhatsApp (último trecho do id), usada para casar os callbacks. */
    public static String chaveMensagem(String idExterno) {
        if (idExterno == null) return null;
        int i = idExterno.lastIndexOf('_');
        return i >= 0 ? idExterno.substring(i + 1) : idExterno;
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public int getCampanhaId() { return campanhaId; }
    public int getContatoId() { return contatoId; }
    public String getConteudo() { return conteudo; }
    public StatusEnvio getStatus() { return status; }
    @JsonIgnore
    public String getIdExterno() { return idExterno; }
    public int getTentativas() { return tentativas; }
    public LocalDateTime getDataHoraEnvio() { return dataHoraEnvio; }
    public LocalDateTime getProximaTentativa() { return proximaTentativa; }
    public String getDetalhe() { return detalhe; }
}
