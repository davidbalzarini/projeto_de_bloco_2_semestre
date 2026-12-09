package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.PerfilUsuario;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.model.exception.AcessoNegadoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;

import java.time.LocalDateTime;

/**
 * C08 · Disparo agendado de um template para uma segmentação (RF03, RF06, UC03, UC06, UC10).
 * TP4 (MR04): intervalo mínimo entre mensagens para respeitar os limites do WhatsApp.
 */
public class Campanha {

    public static final int INTERVALO_MINIMO = 5;
    public static final int INTERVALO_MAXIMO = 300;
    public static final int INTERVALO_PADRAO = 15;

    private int id;
    private final String nome;
    private final LocalDateTime dataHoraAgendada;
    private StatusCampanha status;
    private final LocalDateTime dataCriacao;
    private LocalDateTime dataCancelamento;
    private LocalDateTime dataConclusao;
    private final int operadorId;
    private Integer canceladaPorId;
    private final int templateId;
    private final int intervaloSegundos;

    public Campanha(int id, String nome, LocalDateTime dataHoraAgendada, StatusCampanha status,
                    LocalDateTime dataCriacao, LocalDateTime dataCancelamento, LocalDateTime dataConclusao,
                    int operadorId, Integer canceladaPorId, int templateId, int intervaloSegundos) {
        if (nome == null || nome.isBlank()) throw new RegraNegocioException("Nome da campanha é obrigatório");
        if (dataHoraAgendada == null) throw new RegraNegocioException("Data e horário do disparo são obrigatórios");
        if (intervaloSegundos < INTERVALO_MINIMO || intervaloSegundos > INTERVALO_MAXIMO)
            throw new RegraNegocioException("Intervalo entre mensagens deve ficar entre " + INTERVALO_MINIMO
                    + " e " + INTERVALO_MAXIMO + " segundos");
        this.id = id;
        this.nome = nome.trim();
        this.dataHoraAgendada = dataHoraAgendada.withNano(0);
        this.status = status;
        this.dataCriacao = dataCriacao;
        this.dataCancelamento = dataCancelamento;
        this.dataConclusao = dataConclusao;
        this.operadorId = operadorId;
        this.canceladaPorId = canceladaPorId;
        this.templateId = templateId;
        this.intervaloSegundos = intervaloSegundos;
    }

    /** UC03 passo 6: cria a campanha PENDENTE; FA1 rejeita data/horário no passado. */
    public static Campanha agendar(String nome, LocalDateTime dataHora, int operadorId, int templateId,
                                   Integer intervaloSegundos, LocalDateTime agora) {
        if (dataHora == null) throw new RegraNegocioException("Data e horário do disparo são obrigatórios");
        if (!dataHora.isAfter(agora))
            throw new RegraNegocioException("A data/horário do disparo deve ser futura. Informe nova data/horário.");
        int intervalo = intervaloSegundos == null ? INTERVALO_PADRAO : intervaloSegundos;
        return new Campanha(0, nome, dataHora, StatusCampanha.PENDENTE, agora, null, null,
                operadorId, null, templateId, intervalo);
    }

    /** UC06: só o Gestor ou o Operador responsável cancelam, e apenas antes do horário (FA1). */
    public void cancelar(Usuario por, LocalDateTime agora) {
        boolean responsavel = por.getPerfil() == PerfilUsuario.GESTOR || por.getId() == operadorId;
        if (!responsavel)
            throw new AcessoNegadoException("Apenas o gestor ou o operador responsável pode cancelar esta campanha", false);
        if (status != StatusCampanha.PENDENTE || !agora.isBefore(dataHoraAgendada))
            throw new RegraNegocioException("A campanha já foi disparada ou encerrada; não é mais possível cancelar.");
        status = StatusCampanha.CANCELADA;
        dataCancelamento = agora;
        canceladaPorId = por.getId();
    }

    public boolean estaNoHorario(LocalDateTime agora) {
        return status == StatusCampanha.PENDENTE && !agora.isBefore(dataHoraAgendada);
    }

    /** UC10 passo 1: o Agendador inicia o disparo. */
    public void iniciarDisparo() {
        if (status != StatusCampanha.PENDENTE)
            throw new RegraNegocioException("Somente campanhas pendentes podem ser disparadas");
        status = StatusCampanha.EM_EXECUCAO;
    }

    public void concluir(LocalDateTime agora) {
        if (status == StatusCampanha.EM_EXECUCAO) {
            status = StatusCampanha.CONCLUIDA;
            dataConclusao = agora;
        }
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public String getNome() { return nome; }
    public LocalDateTime getDataHoraAgendada() { return dataHoraAgendada; }
    public StatusCampanha getStatus() { return status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataCancelamento() { return dataCancelamento; }
    public LocalDateTime getDataConclusao() { return dataConclusao; }
    public int getOperadorId() { return operadorId; }
    public Integer getCanceladaPorId() { return canceladaPorId; }
    public int getTemplateId() { return templateId; }
    public int getIntervaloSegundos() { return intervaloSegundos; }
}
