package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.MensagemRequest;
import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.mensageria.ServicoMensageriaSimulado;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.model.exception.AcessoNegadoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.StatusEntregaService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.logging.Logger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Ponto de entrada dos callbacks da API de Mensageria WhatsApp (ator externo).
 * message.ack -> UC11 Registrar Status de Entrega; message -> UC15 Registrar Descadastro.
 * Se comunicazap.webhook.hmac-key estiver configurada, confere a assinatura X-Webhook-Hmac (HMAC-SHA512) do WAHA.
 */
@RestController
@RequestMapping("/api")
public class WebhookController {

    private static final Logger LOG = Logger.getLogger(WebhookController.class.getName());

    private final StatusEntregaService statusEntrega;
    private final ServicoMensageria mensageria;
    private final AutenticacaoService autenticacao;
    private final ObjectMapper json;
    private final String chaveHmac;

    public WebhookController(StatusEntregaService statusEntrega, ServicoMensageria mensageria,
                             AutenticacaoService autenticacao, ObjectMapper json,
                             @Value("${comunicazap.webhook.hmac-key:}") String chaveHmac) {
        this.statusEntrega = statusEntrega;
        this.mensageria = mensageria;
        this.autenticacao = autenticacao;
        this.json = json;
        this.chaveHmac = chaveHmac;
    }

    /** O corpo chega como texto para que a assinatura possa ser conferida sobre os bytes originais. */
    @PostMapping("/webhooks/whatsapp")
    public Map<String, Object> receber(@RequestBody String corpo,
                                       @RequestHeader(value = "X-Webhook-Hmac", required = false) String assinatura)
            throws Exception {
        verificarAssinatura(corpo, assinatura);
        processarEvento(json.readTree(corpo));
        return Map.of("recebido", true);
    }

    /** Apenas no modo simulado: permite demonstrar o descadastro (UC15) sem um celular. */
    @PostMapping("/simulador/mensagem-recebida")
    public Map<String, Object> simularMensagem(@RequestHeader(value = "Authorization", required = false) String auth,
                                               @RequestBody MensagemRequest req) {
        autenticacao.exigirUsuario(auth);
        if (!(mensageria instanceof ServicoMensageriaSimulado sim))
            throw new RegraNegocioException("Disponível apenas com comunicazap.mensageria=simulado");
        sim.simularMensagemRecebida(req.telefone(), req.texto());
        return Map.of("simulado", true);
    }

    void processarEvento(JsonNode evento) {
        String tipo = evento.path("event").asText();
        JsonNode payload = evento.path("payload");
        switch (tipo) {
            case "message.ack" -> {
                String id = idTexto(payload.path("id"));
                if (id == null || !payload.hasNonNull("ack")) return;
                int ack = payload.get("ack").asInt();
                String nomeAck = payload.hasNonNull("ackName") ? payload.get("ackName").asText() : "ack " + ack;
                statusEntrega.receberStatus(id, StatusEnvio.deAck(ack), nomeAck);
            }
            case "message" -> {
                if (payload.path("fromMe").asBoolean(false)) return;
                statusEntrega.aoReceberMensagem(payload.path("from").asText(null), payload.path("body").asText(""));
            }
            case "session.status" -> LOG.info("Sessão WhatsApp: " + payload.path("status").asText());
            default -> LOG.fine("Evento ignorado: " + tipo);
        }
    }

    /** O id pode vir como texto ou como objeto ({"_serialized": "..."}), conforme o engine do WAHA. */
    private static String idTexto(JsonNode id) {
        if (id == null || id.isMissingNode() || id.isNull()) return null;
        if (id.isObject()) return id.hasNonNull("_serialized") ? id.get("_serialized").asText() : null;
        return id.asText();
    }

    private void verificarAssinatura(String corpo, String assinatura) throws Exception {
        if (chaveHmac == null || chaveHmac.isBlank()) return;
        if (assinatura == null) throw new AcessoNegadoException("Assinatura do webhook ausente", true);
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(chaveHmac.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        String esperado = HexFormat.of().formatHex(mac.doFinal(corpo.getBytes(StandardCharsets.UTF_8)));
        if (!MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                assinatura.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)))
            throw new AcessoNegadoException("Assinatura do webhook inválida", true);
    }
}
