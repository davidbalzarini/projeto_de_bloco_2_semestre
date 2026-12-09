package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.Operador;
import br.infnet.comunicazap.model.Usuario;

import java.util.List;
import java.util.Optional;

/** Contrato de acesso aos dados; a implementação fica em CsvUsuarioRepository. */
public interface UsuarioRepository extends Repositorio<Usuario> {

    Optional<Usuario> findByLogin(String login);

    List<Operador> findOperadoresDoGestor(int gestorId);
}
