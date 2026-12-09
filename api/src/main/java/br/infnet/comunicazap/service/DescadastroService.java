package br.infnet.comunicazap.service;

import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.repository.ContatoRepository;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/**
 * UC15 · Registrar Descadastro (opt-out), novo no TP4 (MR02 / LGPD).
 * Quando o cliente responde SAIR (ou PARAR/STOP/CANCELAR), o contato deixa de receber campanhas
 * e recebe uma confirmação.
 */
@Service
public class DescadastroService {

    public static final Set<String> PALAVRAS = Set.of("SAIR", "PARAR", "STOP", "CANCELAR", "DESCADASTRAR");
    public static final String CONFIRMACAO = "Pronto! Você não receberá mais mensagens nossas por aqui. "
            + "Se mudar de ideia, é só falar com a nossa equipe.";

    private static final Logger LOG = Logger.getLogger(DescadastroService.class.getName());

    private final ContatoRepository contatos;
    private final ServicoMensageria mensageria;
    private final Clock relogio;

    public DescadastroService(ContatoRepository contatos, ServicoMensageria mensageria, Clock relogio) {
        this.contatos = contatos;
        this.mensageria = mensageria;
        this.relogio = relogio;
    }

    public static boolean ehPedidoDeDescadastro(String texto) {
        if (texto == null) return false;
        String t = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z]", "").toUpperCase();
        return PALAVRAS.contains(t);
    }

    /** Devolve true quando um contato foi descadastrado. */
    public boolean processarMensagemRecebida(String remetente, String texto) {
        if (!ehPedidoDeDescadastro(texto)) return false;
        Optional<Contato> contato = contatos.findByWhatsappId(remetente);
        if (contato.isEmpty()) {
            contato = mensageria.telefoneDoRemetente(remetente).flatMap(contatos::findByTelefone);
        }
        if (contato.isEmpty()) {
            LOG.info("Pedido de descadastro de remetente desconhecido: " + remetente);
            return false;
        }
        Contato c = contato.get();
        boolean jaEstava = c.isOptOut();
        c.registrarOptOut(LocalDateTime.now(relogio));
        if (c.getWhatsappId() == null) c.definirWhatsappId(remetente);
        contatos.save(c);
        if (!jaEstava) {
            try {
                mensageria.enviar(remetente, CONFIRMACAO);
            } catch (RuntimeException e) {
                LOG.warning("Descadastro registrado, mas a confirmação não foi enviada: " + e.getMessage());
            }
        }
        LOG.info("Contato #" + c.getId() + " descadastrado (opt-out)");
        return true;
    }
}
