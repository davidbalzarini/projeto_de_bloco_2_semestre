package br.infnet.comunicazap.mensageria;

import br.infnet.comunicazap.util.Telefones;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Implementação real da fronteira com o WhatsApp usando o WAHA (WhatsApp HTTP API),
 * que roda em Docker e expõe uma API REST: https://waha.devlike.pro
 * Os callbacks de status (message.ack) e as mensagens recebidas chegam pelo webhook
 * configurado no docker-compose (ver WebhookController).
 */
public class WahaServicoMensageria implements ServicoMensageria {

    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(WahaServicoMensageria.class.getName());

    private final String baseUrl;
    private final String apiKey;
    private final String sessao;
    private final HttpClient http;

    public WahaServicoMensageria(String baseUrl, String apiKey, String sessao) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.sessao = sessao;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    @Override
    public String nome() {
        return "WAHA (" + baseUrl + ", sessão " + sessao + ")";
    }

    // ------------------------------------------------------------------ sessão / conexão

    @Override
    public StatusConexao statusConexao() {
        try {
            Resposta r = chamar("GET", "/api/sessions/" + sessao, null, "application/json");
            if (r.status == 404) return StatusConexao.DESCONECTADO;
            if (r.status >= 400) return StatusConexao.FALHA;
            String status = String.valueOf(lerObjeto(r.corpo).get("status"));
            return switch (status) {
                case "WORKING" -> StatusConexao.CONECTADO;
                case "SCAN_QR_CODE" -> StatusConexao.AGUARDANDO_QR;
                case "STOPPED" -> StatusConexao.DESCONECTADO;
                case "FAILED" -> StatusConexao.FALHA;
                default -> StatusConexao.INICIANDO;
            };
        } catch (FalhaComunicacaoException e) {
            return StatusConexao.INDISPONIVEL;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public String numeroConectado() {
        try {
            Resposta r = chamar("GET", "/api/sessions/" + sessao, null, "application/json");
            if (r.status != 200) return null;
            Object me = lerObjeto(r.corpo).get("me");
            if (me instanceof Map<?, ?> m && m.get("id") != null) return Telefones.deChatId(String.valueOf(m.get("id")));
            return null;
        } catch (FalhaComunicacaoException e) {
            return null;
        }
    }

    @Override
    public void conectar() {
        StatusConexao atual = statusConexao();
        if (atual == StatusConexao.INDISPONIVEL)
            throw new FalhaComunicacaoException("WAHA não está acessível em " + baseUrl
                    + ". Suba o container com: docker compose up -d");
        Resposta r;
        switch (atual) {
            case CONECTADO, AGUARDANDO_QR, INICIANDO -> {
                return;
            }
            case FALHA -> r = chamar("POST", "/api/sessions/" + sessao + "/restart", "{}", "application/json");
            default -> {
                Resposta existe = chamar("GET", "/api/sessions/" + sessao, null, "application/json");
                if (existe.status == 404) {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("name", sessao);
                    corpo.put("start", true);
                    r = chamar("POST", "/api/sessions", escrever(corpo), "application/json");
                } else {
                    r = chamar("POST", "/api/sessions/" + sessao + "/start", "{}", "application/json");
                }
            }
        }
        if (r.status >= 400) throw new FalhaComunicacaoException("WAHA recusou a conexão (HTTP " + r.status + "): " + resumo(r.corpo));
    }

    @Override
    public String qrCode() {
        Resposta r = chamar("GET", "/api/" + sessao + "/auth/qr?format=raw", null, "application/json");
        if (r.status != 200) return null;
        Object valor = lerObjeto(r.corpo).get("value");
        return valor == null ? null : String.valueOf(valor);
    }

    @Override
    public byte[] qrCodePng() {
        try {
            HttpRequest req = base("/api/" + sessao + "/auth/qr").header("Accept", "image/png").GET().build();
            HttpResponse<byte[]> resp = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            return resp.statusCode() == 200 ? resp.body() : null;
        } catch (IOException e) {
            throw new FalhaComunicacaoException("WAHA indisponível: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaComunicacaoException("Operação interrompida", e);
        }
    }

    @Override
    public void desconectar() {
        Resposta r = chamar("POST", "/api/sessions/" + sessao + "/logout", "{}", "application/json");
        if (r.status >= 400 && r.status != 404)
            throw new FalhaComunicacaoException("WAHA recusou o logout (HTTP " + r.status + ")");
    }

    // ------------------------------------------------------------------ mensagens

    @Override
    public Optional<String> resolverDestino(String telefone) {
        String numero = Telefones.normalizar(telefone);
        Resposta r = chamar("GET", "/api/contacts/check-exists?session=" + enc(sessao) + "&phone=" + enc(numero),
                null, "application/json");
        if (r.status >= 500) throw new FalhaComunicacaoException("WAHA falhou ao verificar o número (HTTP " + r.status + ")");
        if (r.status != 200) return Optional.of(numero + "@c.us"); // engine sem suporte: tenta enviar mesmo assim
        Map<String, Object> m = lerObjeto(r.corpo);
        if (!Boolean.TRUE.equals(m.get("numberExists"))) return Optional.empty();
        String chatId = idSerializado(m.get("chatId"));
        return Optional.of(chatId != null ? chatId : numero + "@c.us");
    }

    @Override
    public String enviar(String destino, String texto) {
        String chatId = destino.contains("@") ? destino : Telefones.normalizar(destino) + "@c.us";
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("session", sessao);
        corpo.put("chatId", chatId);
        corpo.put("text", texto);
        corpo.put("linkPreview", false);
        Resposta r = chamar("POST", "/api/sendText", escrever(corpo), "application/json");
        if (r.status >= 400)
            throw new FalhaComunicacaoException("WAHA recusou o envio (HTTP " + r.status + "): " + resumo(r.corpo));
        Map<String, Object> m = lerObjeto(r.corpo);
        String id = idSerializado(m.get("id"));
        if (id == null && m.get("key") instanceof Map<?, ?> key && key.get("id") != null) id = String.valueOf(key.get("id"));
        if (id == null) throw new FalhaComunicacaoException("WAHA não devolveu o id da mensagem");
        return id;
    }

    @Override
    public Optional<String> telefoneDoRemetente(String remetente) {
        if (remetente == null) return Optional.empty();
        if (remetente.endsWith("@c.us") || remetente.endsWith("@s.whatsapp.net"))
            return Optional.of(Telefones.deChatId(remetente));
        if (remetente.endsWith("@lid")) {
            try {
                Resposta r = chamar("GET", "/api/" + sessao + "/lids/" + enc(remetente), null, "application/json");
                if (r.status == 200) {
                    Object pn = lerObjeto(r.corpo).get("pn");
                    if (pn != null) return Optional.of(Telefones.deChatId(String.valueOf(pn)));
                }
            } catch (RuntimeException ignorada) {
                // sem mapeamento LID -> telefone: o chamador tenta pelo whatsappId salvo no contato
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ HTTP

    /** O id pode vir como texto ou como objeto ({"_serialized": "..."}), conforme o engine do WAHA. */
    static String idSerializado(Object id) {
        if (id == null) return null;
        if (id instanceof Map<?, ?> m) {
            Object s = m.get("_serialized");
            if (s != null) return String.valueOf(s);
            Object interno = m.get("id");
            return interno == null ? null : String.valueOf(interno);
        }
        return String.valueOf(id);
    }

    private HttpRequest.Builder base(String caminho) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + caminho)).timeout(Duration.ofSeconds(30));
        if (apiKey != null && !apiKey.isBlank()) b.header("X-Api-Key", apiKey);
        return b;
    }

    private Resposta chamar(String metodo, String caminho, String corpoJson, String accept) {
        HttpRequest.Builder b = base(caminho).header("Accept", accept);
        if (corpoJson != null) {
            b.header("Content-Type", "application/json");
            b.method(metodo, HttpRequest.BodyPublishers.ofString(corpoJson, StandardCharsets.UTF_8));
        } else {
            b.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        long inicio = System.nanoTime();
        try {
            HttpResponse<String> resp;
            try {
                resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (IOException e) {
                if (!"GET".equals(metodo) || e instanceof ConnectException) throw e;
                resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)); // conexão reaproveitada caiu: 1 nova tentativa
            }
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            if (!caminho.startsWith("/api/sessions/" + sessao) || ms > 2000) // não polui o log com o polling de status
                LOG.info("WAHA " + metodo + " " + caminho.replaceAll("phone=\\d+", "phone=***") + " -> HTTP " + resp.statusCode() + " em " + ms + " ms");
            if (resp.statusCode() == 401)
                throw new FalhaComunicacaoException("WAHA recusou a chave de API (confira waha.apiKey e WAHA_API_KEY)");
            return new Resposta(resp.statusCode(), resp.body());
        } catch (ConnectException e) {
            throw new FalhaComunicacaoException("WAHA não está acessível em " + baseUrl, e);
        } catch (HttpTimeoutException e) {
            throw new FalhaComunicacaoException("WAHA não respondeu a tempo", e);
        } catch (IOException e) {
            throw new FalhaComunicacaoException("Erro de comunicação com o WAHA: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaComunicacaoException("Operação interrompida", e);
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    private static Map<String, Object> lerObjeto(String corpo) {
        if (corpo == null || corpo.isBlank()) return new LinkedHashMap<>();
        try {
            return JSON.readValue(corpo, new TypeReference<Map<String, Object>>() { });
        } catch (JsonProcessingException e) {
            throw new FalhaComunicacaoException("Resposta inválida do WAHA: " + e.getOriginalMessage());
        }
    }

    private static String escrever(Object valor) {
        try {
            return JSON.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String resumo(String corpo) {
        if (corpo == null) return "";
        return corpo.length() > 200 ? corpo.substring(0, 200) + "..." : corpo;
    }

    private record Resposta(int status, String corpo) {
    }
}
