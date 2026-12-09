package br.infnet.comunicazap.cli.http;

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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP da API REST do Comunica Zap (o CLI não acessa arquivos nem regras: tudo passa pela API).
 * Usa o java.net.http.HttpClient do próprio JDK e troca JSON com o back-end.
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient http;
    private String token;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1).build();
    }

    public void definirToken(String token) { this.token = token; }
    public String getBaseUrl() { return baseUrl; }

    public Object get(String caminho) { return chamar("GET", caminho, null); }
    public Object post(String caminho, Object corpo) { return chamar("POST", caminho, corpo); }
    public Object put(String caminho, Object corpo) { return chamar("PUT", caminho, corpo); }
    public Object delete(String caminho) { return chamar("DELETE", caminho, null); }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getObjeto(String caminho) {
        return (Map<String, Object>) get(caminho);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getLista(String caminho) {
        return (List<Map<String, Object>>) get(caminho);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> postObjeto(String caminho, Object corpo) {
        return (Map<String, Object>) post(caminho, corpo);
    }

    public byte[] getBytes(String caminho) {
        HttpRequest req = base(caminho).GET().build();
        try {
            HttpResponse<byte[]> r = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() >= 400) {
                String corpo = new String(r.body(), StandardCharsets.UTF_8);
                throw erro(r.statusCode(), corpo);
            }
            return r.body();
        } catch (IOException e) {
            throw semConexao(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Operação interrompida", Map.of());
        }
    }

    /** Jackson converte o JSON em Map/List/String/números, que as telas leem. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static String escrever(Object valor) {
        try {
            return JSON.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object ler(String texto) {
        try {
            return JSON.readValue(texto, Object.class);
        } catch (JsonProcessingException e) {
            throw new ApiException(0, "Resposta inválida da API", Map.of());
        }
    }

    public static String q(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private HttpRequest.Builder base(String caminho) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + caminho))
                .timeout(Duration.ofSeconds(60)).header("Accept", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        return b;
    }

    private Object chamar(String metodo, String caminho, Object corpo) {
        HttpRequest.Builder b = base(caminho);
        if (corpo != null) {
            b.header("Content-Type", "application/json");
            b.method(metodo, HttpRequest.BodyPublishers.ofString(escrever(corpo), StandardCharsets.UTF_8));
        } else {
            b.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        try {
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() >= 400) throw erro(r.statusCode(), r.body());
            String tipo = r.headers().firstValue("Content-Type").orElse("");
            if (r.body() == null || r.body().isBlank()) return null;
            return tipo.contains("json") ? ler(r.body()) : r.body();
        } catch (IOException e) {
            throw semConexao(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Operação interrompida", Map.of());
        }
    }

    private ApiException erro(int status, String corpo) {
        Map<String, Object> m;
        try {
            m = JSON.readValue(corpo, new TypeReference<Map<String, Object>>() { });
        } catch (JsonProcessingException | RuntimeException e) {
            m = new LinkedHashMap<>();
            m.put("erro", corpo);
        }
        Object msg = m.get("erro");
        return new ApiException(status, msg == null ? "Erro HTTP " + status : String.valueOf(msg), m);
    }

    private ApiException semConexao(IOException e) {
        String msg = e instanceof ConnectException
                ? "Não foi possível conectar à API em " + baseUrl + ". O servidor está rodando?"
                : "Erro de comunicação com a API: " + e.getMessage();
        return new ApiException(0, msg, Map.of());
    }
}
