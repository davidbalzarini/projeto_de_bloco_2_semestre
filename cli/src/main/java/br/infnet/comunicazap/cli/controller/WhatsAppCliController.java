package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.http.ApiException;
import br.infnet.comunicazap.cli.view.Console;

import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Telas do UC14 · Conectar WhatsApp da Empresa. */
public class WhatsAppCliController extends CliBase {

    private static final int SEGUNDOS_ESPERA = 120;

    public WhatsAppCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void menu(boolean gestor) {
        while (true) {
            tela.titulo("WhatsApp da empresa");
            executar(this::mostrarStatus);
            if (!gestor) {
                tela.pausar();
                return;
            }
            tela.linha("1 - Conectar (ler QR code)");
            tela.linha("2 - Enviar mensagem de teste");
            tela.linha("3 - Desconectar");
            tela.linha("0 - Voltar");
            switch (tela.lerTexto("Opção")) {
                case "1" -> executar(this::conectar);
                case "2" -> executar(this::teste);
                case "3" -> executar(this::desconectar);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    void mostrarStatus() {
        Map<String, Object> s = api.getObjeto("/api/whatsapp/status");
        tela.linha("Status: " + s.get("status") + (s.get("numero") != null ? " | número " + s.get("numero") : ""));
        tela.linha("Provedor: " + s.get("provedor"));
        if ("INDISPONIVEL".equals(s.get("status")))
            tela.aviso("O WAHA não está rodando. Na pasta do projeto, execute: docker compose up -d");
    }

    /** Inicia a sessão e acompanha até o celular ler o QR code. */
    void conectar() {
        Map<String, Object> s = api.postObjeto("/api/whatsapp/conexao", Map.of());
        if ("CONECTADO".equals(s.get("status"))) {
            tela.sucesso("WhatsApp já está conectado (" + s.get("numero") + ").");
            return;
        }
        tela.linha("No celular: WhatsApp > Configurações > Aparelhos conectados > Conectar um aparelho.");
        long fim = System.currentTimeMillis() + SEGUNDOS_ESPERA * 1000L;
        long ultimoQr = 0;
        while (System.currentTimeMillis() < fim) {
            Map<String, Object> st = api.getObjeto("/api/whatsapp/status");
            String status = String.valueOf(st.get("status"));
            if ("CONECTADO".equals(status)) {
                tela.vazio();
                tela.sucesso("WhatsApp conectado! Número: " + st.get("numero"));
                return;
            }
            if ("FALHA".equals(status)) {
                tela.vazio();
                tela.erro("A sessão falhou. Tente conectar de novo.");
                return;
            }
            if ("AGUARDANDO_QR".equals(status) && System.currentTimeMillis() - ultimoQr > 20_000) {
                ultimoQr = System.currentTimeMillis();
                mostrarQr();
            }
            tela.semQuebra(".");
            dormir(3000);
        }
        tela.vazio();
        tela.aviso("Tempo esgotado. Use a opção Conectar novamente para gerar um novo QR code.");
    }

    private void mostrarQr() {
        try {
            byte[] png = api.getBytes("/api/whatsapp/qr.png");
            Path arquivo = Path.of("qrcode-whatsapp.png").toAbsolutePath();
            Files.write(arquivo, png);
            tela.vazio();
            tela.linha("QR code salvo em: " + arquivo + " (atualiza a cada 20 s)");
            abrir(arquivo);
        } catch (ApiException e) {
            String valor = String.valueOf(api.getObjeto("/api/whatsapp/qr").get("valor"));
            tela.vazio();
            tela.linha("QR code (texto): " + valor);
        } catch (Exception e) {
            tela.erro("Não foi possível salvar o QR code: " + e.getMessage());
        }
        tela.linha("Se preferir, abra o painel do WAHA: http://localhost:3000/dashboard");
    }

    private void abrir(Path arquivo) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(arquivo.toFile());
            }
        } catch (Exception | Error ignorado) {
            // ambiente sem interface gráfica: o caminho do arquivo já foi mostrado
        }
    }

    void teste() {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("telefone", tela.lerTexto("Telefone de destino (com DDD)"));
        corpo.put("texto", tela.lerTexto("Texto (ENTER = mensagem padrão)"));
        Map<String, Object> r = api.postObjeto("/api/whatsapp/teste", corpo);
        tela.sucesso("Mensagem enviada. Id: " + r.get("idExterno"));
    }

    void desconectar() {
        if (!tela.confirmar("Desconectar o WhatsApp? Os disparos ficarão parados até nova conexão")) return;
        api.delete("/api/whatsapp/conexao");
        tela.sucesso("WhatsApp desconectado.");
    }

    private static void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
