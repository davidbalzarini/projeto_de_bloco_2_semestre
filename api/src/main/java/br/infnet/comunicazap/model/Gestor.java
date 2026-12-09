package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.PerfilUsuario;

import java.time.LocalDateTime;

/** C02 · Usuário com privilégios administrativos (UC02, UC07, UC12, UC14). */
public class Gestor extends Usuario {

    public Gestor(int id, String nome, String login, String senhaHash, boolean ativo,
                  int tentativasFalhas, LocalDateTime bloqueadoAte, LocalDateTime dataCriacao) {
        super(id, nome, login, senhaHash, ativo, tentativasFalhas, bloqueadoAte, dataCriacao);
    }

    @Override
    public PerfilUsuario getPerfil() {
        return PerfilUsuario.GESTOR;
    }
}
