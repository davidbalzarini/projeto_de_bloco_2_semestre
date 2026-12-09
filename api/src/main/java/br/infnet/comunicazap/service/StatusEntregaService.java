package br.infnet.comunicazap.service;

import br.infnet.comunicazap.mensageria.OuvinteMensageria;
import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.EventoStatus;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.repository.EnvioRepository;
import br.infnet.comunicazap.repository.EventoStatusRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * UC11 · Registrar Status de Entrega. Recebe os callbacks da API (via webhook ou simulador),
 * localiza o envio, atualiza o status atual e grava o EventoStatus da linha do tempo.
 * Também repassa mensagens recebidas para o descadastro (UC15).
 */
@Service
public class StatusEntregaService implements OuvinteMensageria {

    private static final Logger LOG = Logger.getLogger(StatusEntregaService.class.getName());
    private static final int SEGUNDOS_RETENCAO = 120;

    private final EnvioRepository envios;
    private final EventoStatusRepository eventos;
    private final DescadastroService descadastro;
    private final Clock relogio;
    /** Callbacks que chegaram antes de o envio registrar o idExterno (corrida entre resposta e webhook). */
    private final List<Pendente> pendentes = new ArrayList<>();

    public StatusEntregaService(EnvioRepository envios, EventoStatusRepository eventos,
                                DescadastroService descadastro, ServicoMensageria mensageria, Clock relogio) {
        this.envios = envios;
        this.eventos = eventos;
        this.descadastro = descadastro;
        this.relogio = relogio;
        mensageria.registrarOuvinte(this); // o simulador entrega os eventos por aqui; o WAHA usa o webhook
    }

    @Override
    public void aoReceberStatus(String idExterno, StatusEnvio status, String detalhe) {
        receberStatus(idExterno, status, detalhe);
    }

    @Override
    public void aoReceberMensagem(String remetente, String texto) {
        descadastro.processarMensagemRecebida(remetente, texto);
    }

    /** Passos 2 e 3: identifica a mensagem e atualiza o status. FA1: não localizada -> log para análise. */
    public synchronized boolean receberStatus(String idExterno, StatusEnvio status, String detalhe) {
        if (status == null || status == StatusEnvio.PENDENTE) return false;
        LocalDateTime agora = LocalDateTime.now(relogio);
        Optional<Envio> encontrado = envios.findByIdExterno(idExterno);
        if (encontrado.isEmpty()) {
            pendentes.add(new Pendente(idExterno, status, detalhe, agora));
            LOG.info("Status " + status + " para mensagem não localizada (" + idExterno + "); guardado para nova tentativa");
            limparPendentesAntigos(agora);
            return false;
        }
        return aplicar(encontrado.get(), status, detalhe, agora);
    }

    /** Chamado pelo disparo logo após gravar o idExterno, para aplicar callbacks que chegaram antes. */
    public synchronized void reprocessarPendentes(String idExterno) {
        String chave = Envio.chaveMensagem(idExterno);
        LocalDateTime agora = LocalDateTime.now(relogio);
        Iterator<Pendente> it = pendentes.iterator();
        while (it.hasNext()) {
            Pendente p = it.next();
            if (chave != null && chave.equals(Envio.chaveMensagem(p.idExterno()))) {
                it.remove();
                envios.findByIdExterno(p.idExterno()).ifPresent(e -> aplicar(e, p.status(), p.detalhe(), agora));
            }
        }
        limparPendentesAntigos(agora);
    }

    /** Registra no histórico um status gerado pelo próprio sistema (ex.: ENVIADO, FALHA de comunicação). */
    public void registrarEvento(Envio envio, StatusEnvio status, String detalhe) {
        eventos.save(new EventoStatus(0, envio.getId(), status, LocalDateTime.now(relogio), detalhe));
    }

    private boolean aplicar(Envio envio, StatusEnvio status, String detalhe, LocalDateTime agora) {
        boolean mudou = envio.atualizarStatus(status);
        eventos.save(new EventoStatus(0, envio.getId(), status, agora, detalhe));
        if (mudou) envios.save(envio);
        return mudou;
    }

    private void limparPendentesAntigos(LocalDateTime agora) {
        pendentes.removeIf(p -> p.recebidoEm().plusSeconds(SEGUNDOS_RETENCAO).isBefore(agora));
    }

    private record Pendente(String idExterno, StatusEnvio status, String detalhe, LocalDateTime recebidoEm) {
    }
}
