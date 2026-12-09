package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.model.exception.AcessoNegadoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regras do UC03 (agendar) e do UC06 (cancelar). */
class CampanhaTest {

    private final LocalDateTime agora = LocalDateTime.of(2026, 12, 9, 10, 0);
    private final Gestor gestor = new Gestor(1, "Gestor", "admin", "x", true, 0, null, agora);
    private final Operador responsavel = new Operador(2, "Op", "operador", "x", true, 0, null, agora, 1);
    private final Operador outro = new Operador(3, "Outro", "outro", "x", true, 0, null, agora, 1);

    @Test
    void naoAgendaNoPassado() {
        assertThrows(RegraNegocioException.class,
                () -> Campanha.agendar("Natal", agora.minusMinutes(1), 2, 1, null, agora));
    }

    @Test
    void agendaComoPendenteComIntervaloPadrao() {
        Campanha c = Campanha.agendar("Natal", agora.plusHours(1), 2, 1, null, agora);
        assertEquals(StatusCampanha.PENDENTE, c.getStatus());
        assertEquals(Campanha.INTERVALO_PADRAO, c.getIntervaloSegundos());
    }

    @Test
    void responsavelCancelaAntesDoHorario() {
        Campanha c = Campanha.agendar("Natal", agora.plusHours(1), 2, 1, null, agora);
        c.cancelar(responsavel, agora);
        assertEquals(StatusCampanha.CANCELADA, c.getStatus());
    }

    @Test
    void gestorTambemCancela() {
        Campanha c = Campanha.agendar("Natal", agora.plusHours(1), 2, 1, null, agora);
        c.cancelar(gestor, agora);
        assertEquals(StatusCampanha.CANCELADA, c.getStatus());
    }

    @Test
    void outroOperadorNaoCancela() {
        Campanha c = Campanha.agendar("Natal", agora.plusHours(1), 2, 1, null, agora);
        assertThrows(AcessoNegadoException.class, () -> c.cancelar(outro, agora));
    }

    @Test
    void naoCancelaDepoisDoHorario() {
        Campanha c = Campanha.agendar("Natal", agora.plusHours(1), 2, 1, null, agora);
        assertThrows(RegraNegocioException.class, () -> c.cancelar(responsavel, agora.plusHours(2)));
    }
}
