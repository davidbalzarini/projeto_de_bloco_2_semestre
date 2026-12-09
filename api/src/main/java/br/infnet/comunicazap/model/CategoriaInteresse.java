package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;

/** C04 · Categoria de interesse usada no cadastro e na segmentação (RF01, UC13). */
public class CategoriaInteresse {

    private int id;
    private final String nome;
    private final String descricao;

    public CategoriaInteresse(int id, String nome, String descricao) {
        if (nome == null || nome.isBlank()) throw new RegraNegocioException("Nome da categoria é obrigatório");
        if (nome.length() > 50) throw new RegraNegocioException("Nome da categoria deve ter até 50 caracteres");
        this.id = id;
        this.nome = nome.trim();
        this.descricao = descricao == null ? "" : descricao.trim();
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
}
