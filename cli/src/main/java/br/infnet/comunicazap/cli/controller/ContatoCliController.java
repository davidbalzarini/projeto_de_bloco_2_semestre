package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.http.ApiException;
import br.infnet.comunicazap.cli.view.Console;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Telas de contatos: UC01, UC04, UC05 e UC09. */
public class ContatoCliController extends CliBase {

    public ContatoCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void menu(boolean operador) {
        while (true) {
            tela.titulo("Contatos");
            tela.linha("1 - Listar / buscar contatos");
            tela.linha("2 - Novo contato");
            if (operador) {
                tela.linha("3 - Atualizar dados de um contato");
                tela.linha("4 - Importar contatos de planilha (CSV)");
            }
            tela.linha("5 - Histórico de interações de um contato");
            tela.linha("0 - Voltar");
            String op = tela.lerTexto("Opção");
            switch (op) {
                case "1" -> executar(this::listar);
                case "2" -> executar(this::cadastrar);
                case "3" -> { if (operador) executar(this::atualizar); }
                case "4" -> { if (operador) executar(this::importar); }
                case "5" -> executar(this::historico);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    void listar() {
        String busca = tela.lerTexto("Buscar por nome ou telefone (ENTER = todos)");
        List<Map<String, Object>> contatos = api.getLista("/api/contatos" + (busca.isBlank() ? "" : "?busca=" + ApiClient.q(busca)));
        List<Map<String, Object>> cats = categorias();
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> c : contatos) {
            String situacao = Boolean.TRUE.equals(c.get("optOut")) ? "DESCADASTRADO"
                    : Boolean.TRUE.equals(c.get("ativo")) ? "ativo" : "inativo";
            linhas.add(List.of(Console.texto(c, "id"), Console.texto(c, "nomeCompleto"), Console.texto(c, "telefoneFormatado"),
                    nomesCategorias(c.get("categoriaIds"), cats), Console.texto(c, "regiao"), situacao));
        }
        tela.tabela(List.of("ID", "Nome", "Telefone", "Categorias", "Região", "Situação"), linhas);
    }

    /** UC01: em caso de telefone duplicado (FA2) oferece atualizar o contato existente (UC05). */
    void cadastrar() {
        tela.titulo("Novo contato");
        List<Map<String, Object>> cats = categorias();
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nomeCompleto", tela.lerTexto("Nome completo"));
        corpo.put("telefone", tela.lerTexto("Telefone com DDD (ex.: 21 99999-8888)"));
        tela.linha("Categorias de interesse:");
        mostrarCategorias(cats);
        corpo.put("categoriaIds", lerIds("Categoria(s) (ex.: 1 ou 1,3)", false));
        corpo.put("regiao", tela.lerTexto("Região/bairro (opcional)"));
        try {
            Map<String, Object> c = api.postObjeto("/api/contatos", corpo);
            tela.sucesso("Contato #" + c.get("id") + " cadastrado: " + c.get("nomeCompleto"));
        } catch (ApiException e) {
            tela.erro(e.getMessage());
            if (e.getStatus() == 409 && e.getCorpo().get("contatoExistenteId") != null) {
                if (tela.confirmar("Deseja atualizar o contato existente com estes dados?")) {
                    int id = ((Number) e.getCorpo().get("contatoExistenteId")).intValue();
                    try {
                        api.put("/api/contatos/" + id, corpo);
                        tela.sucesso("Contato #" + id + " atualizado.");
                    } catch (ApiException e2) {
                        tela.erro(e2.getMessage());
                    }
                } else {
                    tela.aviso("Operação cancelada.");
                }
            }
        }
    }

    /** UC05: campos em branco mantêm o valor atual. */
    @SuppressWarnings("unchecked")
    void atualizar() {
        int id = tela.lerInteiro("ID do contato");
        Map<String, Object> atual = api.getObjeto("/api/contatos/" + id);
        List<Map<String, Object>> cats = categorias();
        tela.linha("Dados atuais: " + atual.get("nomeCompleto") + " | " + atual.get("telefoneFormatado") + " | "
                + nomesCategorias(atual.get("categoriaIds"), cats) + " | " + atual.get("regiao")
                + (Boolean.TRUE.equals(atual.get("optOut")) ? " | DESCADASTRADO" : ""));
        tela.linha("Deixe em branco para manter.");
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nomeCompleto", tela.lerTexto("Nome completo"));
        corpo.put("telefone", tela.lerTexto("Telefone"));
        mostrarCategorias(cats);
        corpo.put("categoriaIds", lerIds("Categoria(s)", false));
        String regiao = tela.lerTexto("Região (\"-\" para apagar)");
        corpo.put("regiao", regiao.isBlank() ? null : regiao.equals("-") ? "" : regiao);
        if (Boolean.TRUE.equals(atual.get("optOut"))
                && tela.confirmar("O cliente voltou a autorizar o recebimento de mensagens?")) {
            corpo.put("optOut", false);
        }
        Map<String, Object> c = (Map<String, Object>) api.put("/api/contatos/" + id, corpo);
        tela.sucesso("Contato atualizado: " + c.get("nomeCompleto") + " | " + c.get("telefoneFormatado"));
    }

    /** UC09: lê o arquivo local, mostra a prévia e confirma. */
    @SuppressWarnings("unchecked")
    void importar() {
        tela.titulo("Importar contatos");
        tela.linha("A planilha deve ser salva como CSV com o cabeçalho: nome;telefone;categorias;regiao");
        tela.linha("Várias categorias na mesma célula: separe com |  (ex.: Promoções|Lançamentos)");
        String caminho = tela.lerTexto("Caminho do arquivo .csv").replace("\"", "");
        Path arquivo = Path.of(caminho);
        String conteudo;
        try {
            byte[] bytes = Files.readAllBytes(arquivo);
            conteudo = new String(bytes, StandardCharsets.UTF_8);
            if (conteudo.contains("�")) conteudo = new String(bytes, java.nio.charset.Charset.forName("windows-1252"));
        } catch (IOException e) {
            tela.erro("Não foi possível ler o arquivo: " + e.getMessage());
            return;
        }
        Map<String, Object> corpo = Map.of("nomeArquivo", arquivo.getFileName().toString(), "conteudo", conteudo);
        Map<String, Object> previa = api.postObjeto("/api/importacoes/previa", corpo);
        List<Map<String, Object>> validos = (List<Map<String, Object>>) previa.get("validos");
        List<Object> rejeitadas = (List<Object>) previa.get("rejeitadas");
        tela.linha("Linhas lidas: " + previa.get("totalLinhas") + " | válidas: " + validos.size()
                + " | rejeitadas: " + rejeitadas.size());
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> v : validos)
            linhas.add(List.of(Console.texto(v, "nomeCompleto"), Console.texto(v, "telefoneFormatado"), Console.texto(v, "regiao")));
        tela.tabela(List.of("Nome", "Telefone", "Região"), linhas);
        if (!rejeitadas.isEmpty()) {
            tela.aviso("Linhas rejeitadas (corrija e importe novamente):");
            for (Object r : rejeitadas) tela.info(String.valueOf(r));
        }
        if (validos.isEmpty()) return;
        if (tela.confirmar("Confirmar a importação de " + validos.size() + " contato(s)?")) {
            Map<String, Object> imp = api.postObjeto("/api/importacoes", corpo);
            tela.sucesso("Importação #" + imp.get("id") + ": " + imp.get("totalImportados") + " contato(s) gravado(s).");
        }
    }

    /** UC04: histórico com filtros opcionais. */
    void historico() {
        int id = tela.lerInteiro("ID do contato");
        Map<String, Object> c = api.getObjeto("/api/contatos/" + id);
        String status = tela.lerTexto("Filtrar por status (ENVIADO, ENTREGUE, LIDO, FALHA, PENDENTE ou ENTER)").toUpperCase();
        String inicio = tela.lerTexto("De (dd/mm/aaaa ou ENTER)");
        String fim = tela.lerTexto("Até (dd/mm/aaaa ou ENTER)");
        StringBuilder q = new StringBuilder("?");
        if (!status.isBlank()) q.append("status=").append(status).append('&');
        if (!inicio.isBlank()) q.append("inicio=").append(iso(inicio)).append('&');
        if (!fim.isBlank()) q.append("fim=").append(iso(fim)).append('&');
        List<Map<String, Object>> hist = api.getLista("/api/contatos/" + id + "/historico" + q);
        tela.titulo("Histórico de " + c.get("nomeCompleto"));
        if (hist.isEmpty()) {
            tela.aviso("Não há registros para os filtros aplicados.");
            return;
        }
        for (Map<String, Object> e : hist) {
            tela.linha("• " + Console.dataHora(e.get("dataHoraEnvio")) + " | campanha \"" + e.get("campanha") + "\" | "
                    + e.get("status") + (e.get("detalhe") != null ? " (" + e.get("detalhe") + ")" : ""));
            tela.info("\"" + String.valueOf(e.get("conteudo")).replace("\n", " ") + "\"");
            Object eventos = e.get("eventos");
            if (eventos instanceof List<?> lista && !lista.isEmpty()) {
                StringBuilder linha = new StringBuilder("linha do tempo: ");
                for (Object o : lista) {
                    Map<?, ?> ev = (Map<?, ?>) o;
                    linha.append(ev.get("status")).append(" ").append(Console.dataHora(ev.get("dataHora"))).append(" > ");
                }
                tela.info(linha.substring(0, linha.length() - 3));
            }
        }
    }

    private static String iso(String br) {
        return java.time.LocalDate.parse(br, Console.DATA).toString();
    }
}
