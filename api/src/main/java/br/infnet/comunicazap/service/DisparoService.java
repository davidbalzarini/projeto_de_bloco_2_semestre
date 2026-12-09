package br.infnet.comunicazap.service;

import br.infnet.comunicazap.mensageria.FalhaComunicacaoException;
import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.mensageria.StatusConexao;
import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.Segmentacao;
import br.infnet.comunicazap.model.TemplateMensagem;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.repository.CampanhaRepository;
import br.infnet.comunicazap.repository.ContatoRepository;
import br.infnet.comunicazap.repository.EnvioRepository;
import br.infnet.comunicazap.repository.SegmentacaoRepository;
import br.infnet.comunicazap.repository.TemplateRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * UC10 · Executar Disparo Automático de Mensagem.
 * 1) inicia as campanhas cujo horário chegou, gerando um Envio por contato da segmentação;
 * 2) envia a fila respeitando o intervalo da campanha (MR04), uma mensagem por vez;
 * 3) aplica a política de reenvio (FA1) e conclui a campanha quando não há mais pendências.
 */
@Service
public class DisparoService {

    private static final Logger LOG = Logger.getLogger(DisparoService.class.getName());

    private final CampanhaRepository campanhas;
    private final SegmentacaoRepository segmentacoes;
    private final TemplateRepository templates;
    private final ContatoRepository contatos;
    private final EnvioRepository envios;
    private final ServicoMensageria mensageria;
    private final StatusEntregaService statusEntrega;
    private final Map<Integer, LocalDateTime> proximoEnvioPermitido = new ConcurrentHashMap<>();
    private final Random random = new Random();
    private volatile boolean avisouDesconexao;

    public DisparoService(CampanhaRepository campanhas, SegmentacaoRepository segmentacoes, TemplateRepository templates,
                          ContatoRepository contatos, EnvioRepository envios, ServicoMensageria mensageria,
                          StatusEntregaService statusEntrega) {
        this.campanhas = campanhas;
        this.segmentacoes = segmentacoes;
        this.templates = templates;
        this.contatos = contatos;
        this.envios = envios;
        this.mensageria = mensageria;
        this.statusEntrega = statusEntrega;
    }

    /** Passos 1 e 2: identifica as campanhas no horário e monta a mensagem de cada contato. */
    public List<Campanha> iniciarCampanhasNoHorario(LocalDateTime agora) {
        List<Campanha> iniciadas = new ArrayList<>();
        for (Campanha c : campanhas.findByStatus(StatusCampanha.PENDENTE)) {
            if (!c.estaNoHorario(agora)) continue;
            Optional<TemplateMensagem> template = templates.findById(c.getTemplateId());
            Optional<Segmentacao> seg = segmentacoes.findByCampanhaId(c.getId());
            c.iniciarDisparo();
            List<Envio> novos = new ArrayList<>();
            if (template.isPresent() && seg.isPresent()) {
                for (Integer contatoId : seg.get().getContatoIds()) {
                    Optional<Contato> contato = contatos.findById(contatoId);
                    if (contato.isEmpty() || !contato.get().podeReceber()) continue; // descadastrou após o agendamento
                    novos.add(Envio.novo(c.getId(), contatoId, template.get().renderizar(contato.get())));
                }
            }
            envios.saveAll(novos);
            if (novos.isEmpty()) c.concluir(agora);
            campanhas.save(c);
            proximoEnvioPermitido.put(c.getId(), agora);
            iniciadas.add(c);
            LOG.info("Campanha #" + c.getId() + " iniciada com " + novos.size() + " envios");
        }
        return iniciadas;
    }

    /** Passo 3: envia a próxima mensagem de cada campanha em execução, se o intervalo já passou. */
    public int processarFila(LocalDateTime agora) {
        List<Campanha> emExecucao = campanhas.findByStatus(StatusCampanha.EM_EXECUCAO);
        if (emExecucao.isEmpty()) return 0;
        if (mensageria.statusConexao() != StatusConexao.CONECTADO) {
            if (!avisouDesconexao) LOG.warning("WhatsApp desconectado: disparos aguardando a conexão (UC14)");
            avisouDesconexao = true;
            return 0;
        }
        avisouDesconexao = false;
        int enviados = 0;
        for (Campanha c : emExecucao) {
            List<Envio> daCampanha = envios.findByCampanhaId(c.getId());
            if (daCampanha.stream().noneMatch(e -> e.getStatus() == StatusEnvio.PENDENTE)) {
                c.concluir(agora);
                campanhas.save(c);
                proximoEnvioPermitido.remove(c.getId());
                LOG.info("Campanha #" + c.getId() + " concluída");
                continue;
            }
            LocalDateTime liberado = proximoEnvioPermitido.getOrDefault(c.getId(), agora);
            if (agora.isBefore(liberado)) continue;
            Optional<Envio> proximo = daCampanha.stream().filter(e -> e.prontoParaEnviar(agora)).findFirst();
            if (proximo.isEmpty()) continue; // só há reenvios aguardando o horário
            enviarMensagem(proximo.get(), agora);
            enviados++;
            int jitter = random.nextInt(Math.max(1, c.getIntervaloSegundos() / 3) + 1);
            proximoEnvioPermitido.put(c.getId(), agora.plusSeconds(c.getIntervaloSegundos() + jitter));
        }
        return enviados;
    }

    /** Envia um Envio pela fronteira com a API e registra o resultado. */
    public void enviarMensagem(Envio envio, LocalDateTime agora) {
        Contato contato = contatos.findById(envio.getContatoId()).orElse(null);
        if (contato == null || !contato.podeReceber()) {
            envio.registrarFalhaDefinitiva("Contato inativo ou descadastrado", agora);
            envios.save(envio);
            statusEntrega.registrarEvento(envio, StatusEnvio.FALHA, envio.getDetalhe());
            return;
        }
        try {
            String destino = contato.getWhatsappId();
            if (destino == null) {
                Optional<String> resolvido = mensageria.resolverDestino(contato.getTelefone());
                if (resolvido.isEmpty()) {
                    envio.registrarFalhaDefinitiva("Número sem WhatsApp", agora);
                    envios.save(envio);
                    statusEntrega.registrarEvento(envio, StatusEnvio.FALHA, envio.getDetalhe());
                    return;
                }
                destino = resolvido.get();
                contato.definirWhatsappId(destino);
                contatos.save(contato);
            }
            String idExterno = mensageria.enviar(destino, envio.getConteudo());
            envio.registrarEnvio(idExterno, agora);
            envios.save(envio);
            statusEntrega.registrarEvento(envio, StatusEnvio.ENVIADO, "Aceita pela API de mensageria");
            statusEntrega.reprocessarPendentes(idExterno);
        } catch (FalhaComunicacaoException e) {
            envio.registrarFalhaComunicacao(e.getMessage(), agora);
            envios.save(envio);
            if (envio.getStatus() == StatusEnvio.FALHA) {
                statusEntrega.registrarEvento(envio, StatusEnvio.FALHA, "Desistência após "
                        + Envio.MAX_TENTATIVAS + " tentativas: " + e.getMessage());
            }
            LOG.warning("Falha ao enviar envio #" + envio.getId() + " (tentativa " + envio.getTentativas() + "): "
                    + e.getMessage());
        }
    }
}
