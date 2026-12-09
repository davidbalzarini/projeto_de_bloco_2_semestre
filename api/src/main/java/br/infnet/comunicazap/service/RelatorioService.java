package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.RelatorioEngajamento;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.repository.EnvioRepository;
import br.infnet.comunicazap.repository.RelatorioRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** UC07 · Gerar Relatório de Engajamento (somente Gestor). */
@Service
public class RelatorioService {

    private final EnvioRepository envios;
    private final RelatorioRepository relatorios;
    private final Clock relogio;

    public RelatorioService(EnvioRepository envios, RelatorioRepository relatorios, Clock relogio) {
        this.envios = envios;
        this.relatorios = relatorios;
        this.relogio = relogio;
    }

    /** Passo 3: consolida envios e falhas do período e guarda o relatório. FA1 é tratado na tela (temDados). */
    public RelatorioEngajamento gerar(Gestor gestor, LocalDate inicio, LocalDate fim) {
        RelatorioEngajamento r = new RelatorioEngajamento(0, inicio, fim, 0, 0, 0, 0,
                LocalDateTime.now(relogio), gestor.getId());
        r.consolidar(envios.findAll());
        return relatorios.save(r);
    }

    /** FA2: exportação do relatório. */
    public String exportar(int id, String formato) {
        return relatorios.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Relatório " + id + " não encontrado"))
                .exportar(formato);
    }

    public List<RelatorioEngajamento> listar() {
        return relatorios.findAll();
    }
}
