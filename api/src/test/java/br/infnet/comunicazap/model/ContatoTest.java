package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regras do UC01 (validação), MR03 (várias categorias) e UC15 (opt-out). */
class ContatoTest {

    private Contato novo(String telefone, List<Integer> categorias) {
        return new Contato(0, "Maria Souza", telefone, "Tijuca", categorias, LocalDateTime.now(), true, false,
                null, null, 1, null);
    }

    @Test
    void normalizaTelefone() {
        assertEquals("5521998765432", novo("(21) 99876-5432", List.of(1)).getTelefone());
    }

    @Test
    void recusaTelefoneInvalidoESemCategoria() {
        assertThrows(RegraNegocioException.class, () -> novo("123", List.of(1)));
        assertThrows(RegraNegocioException.class, () -> novo("21 99876-5432", List.of()));
    }

    @Test
    void contatoDescadastradoNaoRecebe() {
        Contato c = novo("21 99876-5432", List.of(1, 2));
        c.registrarOptOut(LocalDateTime.now());
        assertFalse(c.podeReceber());
    }
}
