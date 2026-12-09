package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.enums.PerfilUsuario;
import br.infnet.comunicazap.model.exception.AcessoNegadoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.repository.UsuarioRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** UC08 · Autenticar Usuário: valida credenciais e mantém as sessões (token) em memória. */
@Service
public class AutenticacaoService {

    private static final int HORAS_SESSAO = 8;

    private final UsuarioRepository usuarios;
    private final Clock relogio;
    private final Map<String, SessaoAtiva> sessoes = new ConcurrentHashMap<>();

    public AutenticacaoService(UsuarioRepository usuarios, Clock relogio) {
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    /** Fluxo principal: valida login/senha e devolve o token da sessão. FA1: credenciais inválidas. */
    public SessaoAtiva login(String login, String senha) {
        if (login == null || login.isBlank() || senha == null || senha.isBlank())
            throw new RegraNegocioException("Informe usuário e senha");
        LocalDateTime agora = LocalDateTime.now(relogio);
        Usuario u = usuarios.findByLogin(login)
                .orElseThrow(() -> new AcessoNegadoException("Usuário ou senha inválidos", true));
        boolean ok;
        try {
            ok = u.autenticar(senha, agora);
        } finally {
            usuarios.save(u); // grava tentativas/bloqueio mesmo quando a senha está errada
        }
        if (!ok) {
            int restantes = Usuario.LIMITE_TENTATIVAS - u.getTentativasFalhas();
            String aviso = u.estaBloqueado(agora)
                    ? " Conta bloqueada por " + Usuario.MINUTOS_BLOQUEIO + " minutos."
                    : " Tentativas restantes: " + restantes + ".";
            throw new AcessoNegadoException("Usuário ou senha inválidos." + aviso, true);
        }
        SessaoAtiva s = new SessaoAtiva(UUID.randomUUID().toString(), u.getId(), agora.plusHours(HORAS_SESSAO));
        sessoes.put(s.token(), s);
        return s;
    }

    public void logout(String token) {
        if (token != null) sessoes.remove(token);
    }

    /** Usado por todas as rotas protegidas (<<include>> UC08). */
    public Usuario usuarioDoToken(String token) {
        if (token == null || token.isBlank()) throw new AcessoNegadoException("Faça login para continuar", true);
        SessaoAtiva s = sessoes.get(token);
        if (s == null || LocalDateTime.now(relogio).isAfter(s.expiraEm())) {
            if (s != null) sessoes.remove(token);
            throw new AcessoNegadoException("Sessão expirada. Faça login novamente.", true);
        }
        Usuario u = usuarios.findById(s.usuarioId())
                .orElseThrow(() -> new AcessoNegadoException("Usuário não encontrado", true));
        if (!u.isAtivo()) {
            sessoes.remove(token);
            throw new AcessoNegadoException("Conta desativada", true);
        }
        return u;
    }

    /** Extrai o token do cabeçalho "Authorization: Bearer <token>". */
    public static String extrairToken(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) return authorization.substring(7).trim();
        return null;
    }

    /** Usado pelos controllers: qualquer usuário logado. */
    public Usuario exigirUsuario(String authorization) {
        return usuarioDoToken(extrairToken(authorization));
    }

    public Gestor exigirGestor(String authorization) {
        Usuario u = exigirUsuario(authorization);
        exigirPerfil(u, PerfilUsuario.GESTOR);
        return (Gestor) u;
    }

    public Usuario exigirOperador(String authorization) {
        Usuario u = exigirUsuario(authorization);
        exigirPerfil(u, PerfilUsuario.OPERADOR);
        return u;
    }

    public static void exigirPerfil(Usuario u, PerfilUsuario perfil) {
        if (u.getPerfil() != perfil)
            throw new AcessoNegadoException("Funcionalidade disponível apenas para o perfil " + perfil, false);
    }

    public record SessaoAtiva(String token, int usuarioId, LocalDateTime expiraEm) {
    }
}
