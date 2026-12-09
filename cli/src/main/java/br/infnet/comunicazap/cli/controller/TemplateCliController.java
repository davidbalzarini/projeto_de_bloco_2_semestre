package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.view.Console;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Telas do UC02 · Gerenciar Templates de Mensagens. */
public class TemplateCliController extends CliBase {

    public TemplateCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void menu(boolean gestor) {
        while (true) {
            tela.titulo("Templates de mensagem");
            tela.linha("1 - Listar templates");
            tela.linha("2 - Ver texto de um template");
            if (gestor) {
                tela.linha("3 - Novo template");
                tela.linha("4 - Editar template");
                tela.linha("5 - Excluir template");
            }
            tela.linha("0 - Voltar");
            switch (tela.lerTexto("Opção")) {
                case "1" -> executar(this::listar);
                case "2" -> executar(this::ver);
                case "3" -> { if (gestor) executar(this::criar); }
                case "4" -> { if (gestor) executar(this::editar); }
                case "5" -> { if (gestor) executar(this::excluir); }
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    void listar() {
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> t : api.getLista("/api/templates")) {
            String texto = String.valueOf(t.get("texto")).replace("\n", " ");
            linhas.add(List.of(Console.texto(t, "id"), Console.texto(t, "titulo"), texto,
                    Console.dataHora(t.get("dataAtualizacao"))));
        }
        tela.tabela(List.of("ID", "Título", "Texto", "Atualizado em"), linhas);
    }

    void ver() {
        Map<String, Object> t = api.getObjeto("/api/templates/" + tela.lerInteiro("ID do template"));
        tela.titulo(String.valueOf(t.get("titulo")));
        tela.linha(String.valueOf(t.get("texto")));
    }

    void criar() {
        tela.titulo("Novo template");
        tela.linha("Variáveis: {nome} = nome completo, {primeiro_nome} = primeiro nome. Limite: 1024 caracteres.");
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("titulo", tela.lerTexto("Título"));
        corpo.put("texto", tela.lerTextoLongo("Texto da mensagem"));
        Map<String, Object> t = api.postObjeto("/api/templates", corpo);
        tela.sucesso("Template #" + t.get("id") + " criado.");
    }

    void editar() {
        int id = tela.lerInteiro("ID do template");
        Map<String, Object> atual = api.getObjeto("/api/templates/" + id);
        tela.linha("Texto atual:\n" + atual.get("texto"));
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("titulo", tela.lerTexto("Novo título (ENTER mantém)"));
        if (tela.confirmar("Alterar o texto?")) corpo.put("texto", tela.lerTextoLongo("Novo texto"));
        api.put("/api/templates/" + id, corpo);
        tela.sucesso("Template atualizado.");
    }

    void excluir() {
        int id = tela.lerInteiro("ID do template");
        if (!tela.confirmar("Excluir o template #" + id + "?")) return;
        api.delete("/api/templates/" + id);
        tela.sucesso("Template excluído.");
    }
}
