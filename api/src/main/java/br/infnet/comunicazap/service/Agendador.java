package br.infnet.comunicazap.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * C13 · «control» Representa o ator Temporizador (UC10). O Spring chama verificarCampanhas()
 * de tempos em tempos (@Scheduled), numa thread própria; não é persistente.
 */
@Component
public class Agendador {

    private static final Logger LOG = Logger.getLogger(Agendador.class.getName());

    private final DisparoService disparo;
    private final Clock relogio;

    public Agendador(DisparoService disparo, Clock relogio) {
        this.disparo = disparo;
        this.relogio = relogio;
    }

    /** O intervalo vem de comunicazap.agendador.intervalo-ms (padrão: 5 segundos). */
    @Scheduled(initialDelay = 2000, fixedDelayString = "${comunicazap.agendador.intervalo-ms:5000}")
    public void executar() {
        verificarCampanhas(LocalDateTime.now(relogio));
    }

    /** Uma "batida" do temporizador. Erros são registrados para não parar o agendamento. */
    public void verificarCampanhas(LocalDateTime agora) {
        try {
            disparo.iniciarCampanhasNoHorario(agora);
            disparo.processarFila(agora);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Erro no agendador: " + e.getMessage(), e);
        }
    }
}
