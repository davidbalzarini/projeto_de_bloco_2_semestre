package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.PerfilUsuario;

import java.time.LocalDateTime;

/** C03 · Atendente da operação diária (UC01, UC03, UC05, UC09, UC13). Ligado a um Gestor (A01). */
public class Operador extends Usuario {

    private final int gestorId;

    public Operador(int id, String nome, String login, String senhaHash, boolean ativo,
                    int tentativasFalhas, LocalDateTime bloqueadoAte, LocalDateTime dataCriacao, int gestorId) {
        super(id, nome, login, senhaHash, ativo, tentativasFalhas, bloqueadoAte, dataCriacao);
        this.gestorId = gestorId;
    }

    @Override
    public PerfilUsuario getPerfil() {
        return PerfilUsuario.OPERADOR;
    }

    public int getGestorId() {
        return gestorId;
    }
}
