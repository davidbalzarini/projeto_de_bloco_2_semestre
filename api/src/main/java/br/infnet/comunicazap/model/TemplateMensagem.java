package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;

import java.time.LocalDateTime;

/**
 * C06 · Modelo de mensagem pré-aprovado pelo Gestor (RF02, UC02).
 * Variáveis aceitas: {nome} e {primeiro_nome} (TP4 acrescentou {primeiro_nome}).
 */
public class TemplateMensagem {

    public static final int MAX_TEXTO = 1024;
    public static final int MAX_TITULO = 60;

    private int id;
    private String titulo;
    private String texto;
    private final LocalDateTime dataCriacao;
    private LocalDateTime dataAtualizacao;
    private final int gestorId;

    public TemplateMensagem(int id, String titulo, String texto, LocalDateTime dataCriacao,
                            LocalDateTime dataAtualizacao, int gestorId) {
        validar(titulo, texto);
        this.id = id;
        this.titulo = titulo.trim();
        this.texto = texto.trim();
        this.dataCriacao = dataCriacao;
        this.dataAtualizacao = dataAtualizacao;
        this.gestorId = gestorId;
    }

    private static void validar(String titulo, String texto) {
        if (titulo == null || titulo.isBlank()) throw new RegraNegocioException("Título do template é obrigatório");
        if (titulo.trim().length() > MAX_TITULO)
            throw new RegraNegocioException("Título deve ter até " + MAX_TITULO + " caracteres");
        if (texto == null || texto.isBlank()) throw new RegraNegocioException("Texto do template é obrigatório");
        if (texto.trim().length() > MAX_TEXTO)
            throw new RegraNegocioException("Texto excede o limite de " + MAX_TEXTO + " caracteres (tem "
                    + texto.trim().length() + ")");
    }

    /** UC02: edição com a mesma validação da criação (FA2). */
    public void editar(String novoTitulo, String novoTexto, LocalDateTime agora) {
        validar(novoTitulo, novoTexto);
        this.titulo = novoTitulo.trim();
        this.texto = novoTexto.trim();
        this.dataAtualizacao = agora;
    }

    /** UC10 passo 2: monta o texto final para um contato, trocando as variáveis. */
    public String renderizar(Contato c) {
        return texto.replace("{nome}", c.getNomeCompleto())
                .replace("{primeiro_nome}", c.getPrimeiroNome());
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getTexto() { return texto; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
    public int getGestorId() { return gestorId; }
}
