package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.Segmentacao;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.repository.CampanhaRepository;
import br.infnet.comunicazap.repository.EnvioRepository;
import br.infnet.comunicazap.repository.SegmentacaoRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** UC03 · Agendar Disparo de Campanha e UC06 · Cancelar Envio Programado. */
@Service
public class CampanhaService {

    private final CampanhaRepository campanhas;
    private final SegmentacaoRepository segmentacoes;
    private final EnvioRepository envios;
    private final TemplateService templates;
    private final SegmentacaoService segmentacaoService;
    private final Clock relogio;

    public CampanhaService(CampanhaRepository campanhas, SegmentacaoRepository segmentacoes, EnvioRepository envios,
                           TemplateService templates, SegmentacaoService segmentacaoService, Clock relogio) {
        this.campanhas = campanhas;
        this.segmentacoes = segmentacoes;
        this.envios = envios;
        this.templates = templates;
        this.segmentacaoService = segmentacaoService;
        this.relogio = relogio;
    }

    /**
     * UC03: segmenta (inclui UC13, FA2 lista vazia), confere o template, valida a data (FA1)
     * e registra a campanha PENDENTE junto com a segmentação (composição).
     */
    public Campanha agendar(Usuario operador, String nome, int templateId, Integer categoriaId, String regiao,
                            LocalDateTime dataHora, Integer intervaloSegundos) {
        SegmentacaoService.Resultado seg = segmentacaoService.segmentar(categoriaId, regiao);
        templates.buscar(templateId);
        Campanha c = Campanha.agendar(nome, dataHora, operador.getId(), templateId, intervaloSegundos,
                LocalDateTime.now(relogio));
        campanhas.save(c);
        Segmentacao s = seg.segmentacao();
        s.vincularCampanha(c.getId());
        segmentacoes.save(s);
        return c;
    }

    public List<Campanha> listar(StatusCampanha status) {
        return campanhas.findAll().stream()
                .filter(c -> status == null || c.getStatus() == status)
                .sorted(Comparator.comparing(Campanha::getDataHoraAgendada).reversed())
                .toList();
    }

    public Campanha buscar(int id) {
        return campanhas.findById(id).orElseThrow(() -> new NaoEncontradoException("Campanha " + id + " não encontrada"));
    }

    /** Campanha com a segmentação e o resumo dos envios por status (acompanhamento em tempo real, RF04). */
    public Map<String, Object> detalhar(int id) {
        Campanha c = buscar(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("nome", c.getNome());
        m.put("dataHoraAgendada", c.getDataHoraAgendada());
        m.put("status", c.getStatus());
        m.put("intervaloSegundos", c.getIntervaloSegundos());
        m.put("operadorId", c.getOperadorId());
        m.put("templateId", c.getTemplateId());
        m.put("dataConclusao", c.getDataConclusao());
        m.put("segmentacao", segmentacoes.findByCampanhaId(id).orElse(null));
        Map<StatusEnvio, Integer> resumo = new EnumMap<>(StatusEnvio.class);
        for (StatusEnvio s : StatusEnvio.values()) resumo.put(s, 0);
        for (Envio e : envios.findByCampanhaId(id)) resumo.merge(e.getStatus(), 1, Integer::sum);
        m.put("resumoEnvios", resumo);
        return m;
    }

    /** UC06: as regras de quem pode cancelar e até quando estão em Campanha.cancelar (FA1). */
    public Campanha cancelar(Usuario usuario, int id) {
        Campanha c = buscar(id);
        c.cancelar(usuario, LocalDateTime.now(relogio));
        return campanhas.save(c);
    }

    public List<Envio> envios(int campanhaId) {
        buscar(campanhaId);
        return envios.findByCampanhaId(campanhaId);
    }
}
