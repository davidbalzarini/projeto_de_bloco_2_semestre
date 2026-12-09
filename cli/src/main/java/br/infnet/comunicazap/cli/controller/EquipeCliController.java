package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.view.Console;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Telas do UC12 · Gerenciar Equipe de Atendimento. */
public class EquipeCliController extends CliBase {

    public EquipeCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void menu() {
        while (true) {
            tela.titulo("Equipe de atendimento");
            tela.linha("1 - Listar operadores");
            tela.linha("2 - Cadastrar operador");
            tela.linha("3 - Editar operador (nome, senha, reativar)");
            tela.linha("4 - Remover (desativar) operador");
            tela.linha("0 - Voltar");
            switch (tela.lerTexto("Opção")) {
                case "1" -> executar(this::listar);
                case "2" -> executar(this::cadastrar);
                case "3" -> executar(this::editar);
                case "4" -> executar(this::remover);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    void listar() {
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> o : api.getLista("/api/operadores")) {
            linhas.add(List.of(Console.texto(o, "id"), Console.texto(o, "nome"), Console.texto(o, "login"),
                    Boolean.TRUE.equals(o.get("ativo")) ? "ativo" : "inativo"));
        }
        tela.tabela(List.of("ID", "Nome", "Login", "Situação"), linhas);
    }

    void cadastrar() {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", tela.lerTexto("Nome"));
        corpo.put("login", tela.lerTexto("Login"));
        corpo.put("senha", tela.lerTexto("Senha inicial (mín. 6)"));
        Map<String, Object> o = api.postObjeto("/api/operadores", corpo);
        tela.sucesso("Operador #" + o.get("id") + " cadastrado (" + o.get("login") + ").");
    }

    void editar() {
        int id = tela.lerInteiro("ID do operador");
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", tela.lerTexto("Novo nome (ENTER mantém)"));
        corpo.put("senha", tela.lerTexto("Nova senha (ENTER mantém)"));
        String ativo = tela.lerTexto("Situação: a = ativo, i = inativo, ENTER mantém").toLowerCase();
        if (ativo.equals("a")) corpo.put("ativo", true);
        if (ativo.equals("i")) corpo.put("ativo", false);
        api.put("/api/operadores/" + id, corpo);
        tela.sucesso("Operador atualizado.");
    }

    void remover() {
        int id = tela.lerInteiro("ID do operador");
        if (!tela.confirmar("Desativar o operador #" + id + "?")) return;
        api.delete("/api/operadores/" + id);
        tela.sucesso("Operador desativado.");
    }
}
