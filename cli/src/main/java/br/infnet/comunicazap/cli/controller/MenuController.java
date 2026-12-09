package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.http.ApiException;
import br.infnet.comunicazap.cli.view.Console;

import java.util.Map;

/** Login (UC08) e menu principal em loop, conforme o perfil do usuário. */
public class MenuController extends CliBase {

    private final ContatoCliController contatos;
    private final TemplateCliController templates;
    private final CampanhaCliController campanhas;
    private final RelatorioCliController relatorios;
    private final EquipeCliController equipe;
    private final WhatsAppCliController whatsapp;
    private Map<String, Object> usuario;

    public MenuController(ApiClient api, Console tela, ContatoCliController contatos, TemplateCliController templates,
                          CampanhaCliController campanhas, RelatorioCliController relatorios,
                          EquipeCliController equipe, WhatsAppCliController whatsapp) {
        super(api, tela);
        this.contatos = contatos;
        this.templates = templates;
        this.campanhas = campanhas;
        this.relatorios = relatorios;
        this.equipe = equipe;
        this.whatsapp = whatsapp;
    }

    public void run() {
        tela.titulo("Comunica Zap");
        tela.linha("API: " + api.getBaseUrl());
        try {
            api.get("/api/saude");
        } catch (ApiException e) {
            tela.erro(e.getMessage());
            tela.linha("Inicie o servidor (iniciar-servidor.bat) e abra o terminal novamente.");
            return;
        }
        try {
            while (login()) {
                boolean gestor = "GESTOR".equals(usuario.get("perfil"));
                if (gestor) menuGestor();
                else menuOperador();
                api.post("/api/auth/logout", Map.of());
                api.definirToken(null);
                if (!tela.confirmar("Entrar com outro usuário?")) break;
            }
        } catch (Console.EntradaEncerradaException e) {
            tela.vazio();
        }
        tela.linha("Até logo!");
    }

    /** UC08: FA1 permite nova tentativa; a API bloqueia após 5 falhas seguidas. */
    @SuppressWarnings("unchecked")
    private boolean login() {
        while (true) {
            tela.titulo("Login");
            String login = tela.lerTexto("Usuário (ENTER para sair)");
            if (login.isBlank()) return false;
            String senha = tela.lerTexto("Senha");
            try {
                Map<String, Object> r = api.postObjeto("/api/auth/login", Map.of("login", login, "senha", senha));
                api.definirToken(String.valueOf(r.get("token")));
                usuario = (Map<String, Object>) r.get("usuario");
                tela.sucesso("Bem-vindo(a), " + usuario.get("nome") + " (" + usuario.get("perfil") + ")");
                return true;
            } catch (ApiException e) {
                tela.erro(e.getMessage());
            }
        }
    }

    private void menuGestor() {
        while (true) {
            tela.titulo("Menu do Gestor");
            tela.linha("1 - Contatos");
            tela.linha("2 - Templates de mensagem");
            tela.linha("3 - Campanhas");
            tela.linha("4 - Relatório de engajamento");
            tela.linha("5 - Equipe de atendimento");
            tela.linha("6 - WhatsApp da empresa");
            tela.linha("0 - Sair");
            switch (tela.lerTexto("Opção")) {
                case "1" -> contatos.menu(false);
                case "2" -> templates.menu(true);
                case "3" -> campanhas.menu(false);
                case "4" -> relatorios.gerar();
                case "5" -> equipe.menu();
                case "6" -> whatsapp.menu(true);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    private void menuOperador() {
        while (true) {
            tela.titulo("Menu do Operador");
            tela.linha("1 - Contatos");
            tela.linha("2 - Campanhas");
            tela.linha("3 - Templates (consulta)");
            tela.linha("4 - Status do WhatsApp");
            tela.linha("0 - Sair");
            switch (tela.lerTexto("Opção")) {
                case "1" -> contatos.menu(true);
                case "2" -> campanhas.menu(true);
                case "3" -> templates.menu(false);
                case "4" -> whatsapp.menu(false);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }
}
