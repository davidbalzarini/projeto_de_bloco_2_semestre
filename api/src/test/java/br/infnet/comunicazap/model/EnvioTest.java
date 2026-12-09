package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.StatusEnvio;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Regras do UC10 (reenvio) e do UC11 (status só avança). */
class EnvioTest {

    private final LocalDateTime agora = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Test
    void statusSoAvanca() {
        Envio e = Envio.novo(1, 1, "Oi");
        e.registrarEnvio("true_5521@c.us_ABC", agora);
        e.atualizarStatus(StatusEnvio.LIDO);
        assertFalse(e.atualizarStatus(StatusEnvio.ENTREGUE)); // "entregue" atrasado não desfaz "lido"
        assertEquals(StatusEnvio.LIDO, e.getStatus());
    }

    @Test
    void falhaDeComunicacaoTentaDeNovoEDesisteNaTerceira() {
        Envio e = Envio.novo(1, 1, "Oi");
        e.registrarFalhaComunicacao("timeout", agora);
        assertEquals(StatusEnvio.PENDENTE, e.getStatus());
        assertNotNull(e.getProximaTentativa());
        e.registrarFalhaComunicacao("timeout", agora);
        e.registrarFalhaComunicacao("timeout", agora);
        assertEquals(StatusEnvio.FALHA, e.getStatus());
        assertNull(e.getProximaTentativa());
    }

    @Test
    void chaveDaMensagemIgnoraOFormatoDoEndereco() {
        assertEquals(Envio.chaveMensagem("true_5521999@c.us_3EB0ABC"), Envio.chaveMensagem("true_1112223@lid_3EB0ABC"));
    }
}
