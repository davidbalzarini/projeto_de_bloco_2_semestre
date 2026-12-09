package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * C07 · Critérios de filtragem e a lista de contatos resultante (RF03, UC13).
 * Faz parte da Campanha (composição A09).
 */
public class Segmentacao {

    private int id;
    private int campanhaId;
    private final Integer categoriaId;
    private final String regiao;
    private List<Integer> contatoIds = new ArrayList<>();
    private int totalContatos;
    private LocalDateTime dataGeracao;

    public Segmentacao(int id, int campanhaId, Integer categoriaId, String regiao, List<Integer> contatoIds,
                       LocalDateTime dataGeracao) {
        this.id = id;
        this.campanhaId = campanhaId;
        this.categoriaId = categoriaId;
        this.regiao = regiao == null ? "" : regiao.trim();
        this.contatoIds = new ArrayList<>(contatoIds);
        this.totalContatos = contatoIds.size();
        this.dataGeracao = dataGeracao;
    }

    /** Cria uma segmentação ainda não aplicada, só com os critérios. */
    public static Segmentacao comCriterios(Integer categoriaId, String regiao) {
        return new Segmentacao(0, 0, categoriaId, regiao, List.of(), null);
    }

    /**
     * UC13 passo 2: aplica os filtros sobre a base. Entram apenas contatos ativos e sem opt-out (MR02).
     * FA1: lista vazia gera exceção, impedindo o avanço do agendamento (UC03 FA2).
     */
    public List<Contato> aplicar(List<Contato> base, LocalDateTime agora) {
        List<Contato> resultado = new ArrayList<>();
        for (Contato c : base) {
            if (!c.podeReceber()) continue;
            if (categoriaId != null && !c.pertenceACategoria(categoriaId)) continue;
            if (!regiao.isEmpty() && !c.getRegiao().toLowerCase().contains(regiao.toLowerCase())) continue;
            resultado.add(c);
        }
        if (resultado.isEmpty())
            throw new RegraNegocioException("Nenhum contato atende aos critérios informados. Ajuste os filtros.");
        this.contatoIds = resultado.stream().map(Contato::getId).toList();
        this.totalContatos = contatoIds.size();
        this.dataGeracao = agora;
        return resultado;
    }

    public void vincularCampanha(int campanhaId) { this.campanhaId = campanhaId; }
    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public int getCampanhaId() { return campanhaId; }
    public Integer getCategoriaId() { return categoriaId; }
    public String getRegiao() { return regiao; }
    public List<Integer> getContatoIds() { return List.copyOf(contatoIds); }
    public int getTotalContatos() { return totalContatos; }
    public LocalDateTime getDataGeracao() { return dataGeracao; }
}
