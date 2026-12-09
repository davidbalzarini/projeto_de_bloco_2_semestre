package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.Operador;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.repository.UsuarioRepository;
import br.infnet.comunicazap.util.Senhas;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** UC12 · Gerenciar Equipe de Atendimento (somente Gestor). */
@Service
public class EquipeService {

    private final UsuarioRepository usuarios;
    private final Clock relogio;

    public EquipeService(UsuarioRepository usuarios, Clock relogio) {
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    public List<Operador> listarOperadores(Gestor gestor) {
        return usuarios.findOperadoresDoGestor(gestor.getId());
    }

    /** FA1: login já cadastrado impede duplicidade. */
    public Operador cadastrarOperador(Gestor gestor, String nome, String login, String senha) {
        if (login != null && usuarios.findByLogin(login).isPresent())
            throw new RegraNegocioException("Já existe um usuário com o login '" + login.trim().toLowerCase() + "'");
        Usuario.validarSenha(senha);
        Operador o = new Operador(0, nome, login, Senhas.gerarHash(senha), true, 0, null,
                LocalDateTime.now(relogio), gestor.getId());
        return (Operador) usuarios.save(o);
    }

    public Operador editarOperador(Gestor gestor, int id, String nome, String novaSenha, Boolean ativo) {
        Operador o = operadorDoGestor(gestor, id);
        if (nome != null && !nome.isBlank()) o.renomear(nome);
        if (novaSenha != null && !novaSenha.isBlank()) o.alterarSenha(novaSenha);
        if (ativo != null) {
            if (ativo) o.reativar();
            else o.desativar();
        }
        usuarios.save(o);
        return o;
    }

    /** Remover = desativar a conta, preservando o histórico de campanhas e importações do operador. */
    public void removerOperador(Gestor gestor, int id) {
        Operador o = operadorDoGestor(gestor, id);
        o.desativar();
        usuarios.save(o);
    }

    private Operador operadorDoGestor(Gestor gestor, int id) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Operador não encontrado"));
        if (!(u instanceof Operador o) || o.getGestorId() != gestor.getId())
            throw new NaoEncontradoException("Operador não encontrado na sua equipe");
        return o;
    }
}
