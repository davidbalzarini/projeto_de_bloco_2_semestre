package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.http.ApiException;
import br.infnet.comunicazap.cli.view.Console;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Telas do UC03 (com UC13), UC06 e acompanhamento dos envios (RF04). */
public class CampanhaCliController extends CliBase {

    public CampanhaCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void menu(boolean operador) {
        while (true) {
            tela.titulo("Campanhas");
            tela.linha("1 - Nova campanha (segmentar e agendar)" + (operador ? "" : "  [somente Operador]"));
            tela.linha("2 - Listar campanhas");
            tela.linha("3 - Acompanhar uma campanha (status dos envios)");
            tela.linha("4 - Cancelar campanha agendada");
            tela.linha("0 - Voltar");
            switch (tela.lerTexto("Opção")) {
                case "1" -> {
                    if (operador) executar(this::agendar);
                    else tela.aviso("Pelo UC03, quem agenda campanhas é o Operador. Entre como operador para criar uma campanha.");
                }
                case "2" -> executar(this::listar);
                case "3" -> executar(this::acompanhar);
                case "4" -> executar(this::cancelar);
                case "0" -> { return; }
                default -> tela.erro("Opção inválida");
            }
        }
    }

    /** UC03: 1) segmentação (UC13) 2) template 3) data/hora 4) confirmação. */
    void agendar() {
        tela.titulo("Nova campanha");
        List<Map<String, Object>> cats = categorias();
        // UC13 - segmentar
        Integer categoriaId;
        String regiao;
        Map<String, Object> previa;
        while (true) {
            tela.linha("Segmentação (ENTER em todos os filtros = todos os contatos ativos):");
            mostrarCategorias(cats);
            categoriaId = tela.lerInteiroOpcional("Categoria (ENTER = todas)");
            regiao = tela.lerTexto("Região contém (ENTER = todas)");
            Map<String, Object> filtro = new LinkedHashMap<>();
            filtro.put("categoriaId", categoriaId);
            filtro.put("regiao", regiao);
            try {
                previa = api.postObjeto("/api/segmentacoes/previa", filtro);
            } catch (ApiException e) {
                tela.erro(e.getMessage());
                if (tela.confirmar("Ajustar os filtros?")) continue;
                return;
            }
            tela.linha(previa.get("totalContatos") + " contato(s) selecionado(s):");
            for (Object o : (List<?>) previa.get("contatos")) {
                Map<?, ?> c = (Map<?, ?>) o;
                tela.info(c.get("nomeCompleto") + " - " + c.get("telefoneFormatado"));
            }
            if (tela.confirmar("Usar esta lista?")) break;
        }
        // template
        tela.linha("Templates disponíveis:");
        for (Map<String, Object> t : api.getLista("/api/templates")) tela.info(t.get("id") + " - " + t.get("titulo"));
        int templateId = tela.lerInteiro("Template");
        String nome = tela.lerTextoObrigatorio("Nome da campanha");
        LocalDateTime quando = tela.lerDataHora("Data e horário do disparo");
        Integer intervalo = tela.lerInteiroOpcional("Intervalo entre mensagens em segundos (ENTER = 15)");
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", nome);
        corpo.put("templateId", templateId);
        corpo.put("categoriaId", categoriaId);
        corpo.put("regiao", regiao);
        corpo.put("dataHoraAgendada", quando.toString());
        corpo.put("intervaloSegundos", intervalo);
        if (!tela.confirmar("Confirmar o agendamento para " + quando.format(Console.DATA_HORA) + "?")) return;
        Map<String, Object> c = api.postObjeto("/api/campanhas", corpo);
        tela.sucesso("Campanha #" + c.get("id") + " agendada com status " + c.get("status") + ".");
    }

    void listar() {
        String status = tela.lerTexto("Status (PENDENTE, EM_EXECUCAO, CONCLUIDA, CANCELADA ou ENTER)").toUpperCase();
        List<Map<String, Object>> lista = api.getLista("/api/campanhas" + (status.isBlank() ? "" : "?status=" + status));
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> c : lista) {
            linhas.add(List.of(Console.texto(c, "id"), Console.texto(c, "nome"), Console.dataHora(c.get("dataHoraAgendada")),
                    Console.texto(c, "status"), Console.texto(c, "intervaloSegundos") + "s"));
        }
        tela.tabela(List.of("ID", "Nome", "Agendada para", "Status", "Intervalo"), linhas);
    }

    void acompanhar() {
        int id = tela.lerInteiro("ID da campanha");
        Map<String, Object> c = api.getObjeto("/api/campanhas/" + id);
        tela.titulo("Campanha #" + id + " - " + c.get("nome"));
        tela.linha("Status: " + c.get("status") + " | agendada para " + Console.dataHora(c.get("dataHoraAgendada")));
        tela.linha("Envios por status: " + c.get("resumoEnvios"));
        List<List<String>> linhas = new ArrayList<>();
        for (Map<String, Object> e : api.getLista("/api/campanhas/" + id + "/envios")) {
            linhas.add(List.of(Console.texto(e, "id"), Console.texto(e, "contato"), Console.texto(e, "status"),
                    Console.dataHora(e.get("dataHoraEnvio")), Console.texto(e, "tentativas"), Console.texto(e, "detalhe")));
        }
        tela.tabela(List.of("Envio", "Contato", "Status", "Enviado em", "Tent.", "Detalhe"), linhas);
    }

    /** UC06: confirmação antes de cancelar; a API recusa se o horário já passou (FA1). */
    void cancelar() {
        List<Map<String, Object>> pendentes = api.getLista("/api/campanhas?status=PENDENTE");
        if (pendentes.isEmpty()) {
            tela.aviso("Não há campanhas agendadas.");
            return;
        }
        for (Map<String, Object> c : pendentes)
            tela.info(c.get("id") + " - " + c.get("nome") + " (" + Console.dataHora(c.get("dataHoraAgendada")) + ")");
        int id = tela.lerInteiro("ID da campanha a cancelar");
        if (!tela.confirmar("Confirma o cancelamento da campanha #" + id + "?")) return;
        Map<String, Object> c = api.postObjeto("/api/campanhas/" + id + "/cancelar", Map.of());
        tela.sucesso("Campanha #" + id + " agora está " + c.get("status") + ".");
    }
}
