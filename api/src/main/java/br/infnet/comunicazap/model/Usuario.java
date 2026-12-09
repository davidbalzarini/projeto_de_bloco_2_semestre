package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.PerfilUsuario;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.util.Senhas;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

/** C01 · Superclasse abstrata de quem acessa o sistema (UC08, UC12). */
public abstract class Usuario {

    public static final int LIMITE_TENTATIVAS = 5;
    public static final int MINUTOS_BLOQUEIO = 5;

    private int id;
    private String nome;
    private final String login;
    private String senhaHash;
    private boolean ativo;
    private int tentativasFalhas;
    private LocalDateTime bloqueadoAte;
    private final LocalDateTime dataCriacao;

    protected Usuario(int id, String nome, String login, String senhaHash, boolean ativo,
                      int tentativasFalhas, LocalDateTime bloqueadoAte, LocalDateTime dataCriacao) {
        if (nome == null || nome.isBlank()) throw new RegraNegocioException("Nome do usuário é obrigatório");
        if (login == null || !login.matches("[a-zA-Z0-9._-]{3,30}"))
            throw new RegraNegocioException("Login deve ter de 3 a 30 caracteres (letras, números, ponto, _ ou -)");
        this.id = id;
        this.nome = nome.trim();
        this.login = login.trim().toLowerCase();
        this.senhaHash = senhaHash;
        this.ativo = ativo;
        this.tentativasFalhas = tentativasFalhas;
        this.bloqueadoAte = bloqueadoAte;
        this.dataCriacao = dataCriacao;
    }

    public abstract PerfilUsuario getPerfil();

    /** UC08: confere a senha, contando falhas e bloqueando após o limite (FA1). */
    public boolean autenticar(String senha, LocalDateTime agora) {
        if (!ativo) throw new RegraNegocioException("Conta desativada. Procure o gestor.");
        if (estaBloqueado(agora))
            throw new RegraNegocioException("Conta bloqueada por excesso de tentativas. Tente novamente após "
                    + bloqueadoAte.toLocalTime().withNano(0) + ".");
        if (Senhas.confere(senha, senhaHash)) {
            tentativasFalhas = 0;
            bloqueadoAte = null;
            return true;
        }
        tentativasFalhas++;
        if (tentativasFalhas >= LIMITE_TENTATIVAS) bloquear(agora);
        return false;
    }

    public void bloquear(LocalDateTime agora) {
        this.bloqueadoAte = agora.plusMinutes(MINUTOS_BLOQUEIO);
        this.tentativasFalhas = 0;
    }

    public boolean estaBloqueado(LocalDateTime agora) {
        return bloqueadoAte != null && agora.isBefore(bloqueadoAte);
    }

    public static void validarSenha(String senha) {
        if (senha == null || senha.length() < 6) throw new RegraNegocioException("A senha deve ter pelo menos 6 caracteres");
    }

    public void alterarSenha(String novaSenha) {
        validarSenha(novaSenha);
        this.senhaHash = Senhas.gerarHash(novaSenha);
    }

    public void renomear(String novoNome) {
        if (novoNome == null || novoNome.isBlank()) throw new RegraNegocioException("Nome do usuário é obrigatório");
        this.nome = novoNome.trim();
    }

    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
        this.tentativasFalhas = 0;
        this.bloqueadoAte = null;
    }

    public void definirId(int id) {
        this.id = id;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getLogin() { return login; }
    @JsonIgnore
    public String getSenhaHash() { return senhaHash; }
    public boolean isAtivo() { return ativo; }
    @JsonIgnore
    public int getTentativasFalhas() { return tentativasFalhas; }
    @JsonIgnore
    public LocalDateTime getBloqueadoAte() { return bloqueadoAte; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
}
