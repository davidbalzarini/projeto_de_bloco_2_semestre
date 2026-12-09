package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.util.Telefones;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * C05 · Cliente que recebe mensagens (RF01, RF05, UC01, UC05, UC09).
 * TP4: passa a ter uma ou mais categorias (MR03), registro de descadastro/opt-out (MR02)
 * e o identificador de chat do WhatsApp resolvido no primeiro envio (MR01).
 */
public class Contato {

    public static final int MAX_NOME = 150;

    private int id;
    private String nomeCompleto;
    private String telefone;
    private String regiao;
    private List<Integer> categoriaIds;
    private final LocalDateTime dataCadastro;
    private boolean ativo;
    private boolean optOut;
    private LocalDateTime dataOptOut;
    private String whatsappId;
    private final int cadastradoPorId;
    private final Integer importacaoId;

    public Contato(int id, String nomeCompleto, String telefone, String regiao, List<Integer> categoriaIds,
                   LocalDateTime dataCadastro, boolean ativo, boolean optOut, LocalDateTime dataOptOut,
                   String whatsappId, int cadastradoPorId, Integer importacaoId) {
        this.id = id;
        this.dataCadastro = dataCadastro;
        this.ativo = ativo;
        this.optOut = optOut;
        this.dataOptOut = dataOptOut;
        this.whatsappId = whatsappId;
        this.cadastradoPorId = cadastradoPorId;
        this.importacaoId = importacaoId;
        aplicarDados(nomeCompleto, telefone, regiao, categoriaIds);
    }

    /** UC05: atualiza os dados cadastrais validando tudo antes de alterar (FA1 mantém os dados anteriores). */
    public void atualizar(String nome, String telefone, List<Integer> categoriaIds, String regiao) {
        String telefoneAnterior = this.telefone;
        aplicarDados(nome, telefone, regiao, categoriaIds);
        if (!this.telefone.equals(telefoneAnterior)) this.whatsappId = null;
    }

    private void aplicarDados(String nome, String tel, String reg, List<Integer> categorias) {
        List<String> pendentes = new ArrayList<>();
        if (nome == null || nome.isBlank()) pendentes.add("nome completo");
        if (tel == null || tel.isBlank()) pendentes.add("telefone");
        if (categorias == null || categorias.isEmpty()) pendentes.add("categoria de interesse");
        if (!pendentes.isEmpty())
            throw new RegraNegocioException("Campos obrigatórios não informados: " + String.join(", ", pendentes));
        if (nome.trim().length() > MAX_NOME)
            throw new RegraNegocioException("Nome deve ter até " + MAX_NOME + " caracteres");
        String normalizado = Telefones.normalizar(tel);
        if (!Telefones.valido(normalizado))
            throw new RegraNegocioException("Telefone inválido. Use DDD + número, ex.: 21 99999-8888");
        this.nomeCompleto = nome.trim();
        this.telefone = normalizado;
        this.regiao = reg == null ? "" : reg.trim();
        this.categoriaIds = new ArrayList<>(new LinkedHashSet<>(categorias));
    }

    /** UC15 / MR02: o cliente pediu para não receber mais mensagens. */
    public void registrarOptOut(LocalDateTime quando) {
        if (!optOut) {
            optOut = true;
            dataOptOut = quando;
        }
    }

    /** O operador pode reativar o recebimento se o cliente voltar a consentir. */
    public void removerOptOut() {
        optOut = false;
        dataOptOut = null;
    }

    /** Pode entrar em nova segmentação/disparo? */
    public boolean podeReceber() {
        return ativo && !optOut;
    }

    public boolean pertenceACategoria(int categoriaId) {
        return categoriaIds.contains(categoriaId);
    }

    public void desativar() { this.ativo = false; }
    public void reativar() { this.ativo = true; }
    public void definirWhatsappId(String whatsappId) { this.whatsappId = whatsappId; }
    public void definirId(int id) { this.id = id; }

    public int getId() { return id; }
    public String getNomeCompleto() { return nomeCompleto; }
    @JsonIgnore
    public String getPrimeiroNome() { return nomeCompleto.split("\\s+")[0]; }
    public String getTelefoneFormatado() { return Telefones.formatar(telefone); }
    public String getTelefone() { return telefone; }
    public String getRegiao() { return regiao; }
    public List<Integer> getCategoriaIds() { return List.copyOf(categoriaIds); }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public boolean isAtivo() { return ativo; }
    public boolean isOptOut() { return optOut; }
    public LocalDateTime getDataOptOut() { return dataOptOut; }
    @JsonIgnore
    public String getWhatsappId() { return whatsappId; }
    public int getCadastradoPorId() { return cadastradoPorId; }
    public Integer getImportacaoId() { return importacaoId; }
}
