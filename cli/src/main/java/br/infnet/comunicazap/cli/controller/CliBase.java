package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.http.ApiException;
import br.infnet.comunicazap.cli.view.Console;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Base dos controllers do terminal: conduz o fluxo e trata os erros vindos da API sem derrubar o programa. */
public abstract class CliBase {

    protected final ApiClient api;
    protected final Console tela;

    protected CliBase(ApiClient api, Console tela) {
        this.api = api;
        this.tela = tela;
    }

    /** Executa uma ação mostrando a mensagem de erro da API, se houver. */
    protected void executar(Runnable acao) {
        try {
            acao.run();
        } catch (ApiException e) {
            tela.erro(e.getMessage());
        } catch (Console.EntradaEncerradaException e) {
            throw e;
        } catch (RuntimeException e) {
            tela.erro("Não foi possível concluir: " + e.getMessage());
        }
    }

    protected List<Map<String, Object>> categorias() {
        return api.getLista("/api/categorias");
    }

    protected String nomesCategorias(Object ids, List<Map<String, Object>> categorias) {
        List<String> nomes = new ArrayList<>();
        if (ids instanceof List<?> l) {
            for (Object id : l) {
                for (Map<String, Object> c : categorias) {
                    if (String.valueOf(c.get("id")).equals(String.valueOf(id))) nomes.add(String.valueOf(c.get("nome")));
                }
            }
        }
        return String.join(", ", nomes);
    }

    protected void mostrarCategorias(List<Map<String, Object>> categorias) {
        for (Map<String, Object> c : categorias) tela.info(c.get("id") + " - " + c.get("nome"));
    }

    /** Lê uma lista de ids separados por vírgula (ex.: 1,3). */
    protected List<Integer> lerIds(String rotulo, boolean obrigatorio) {
        while (true) {
            String t = tela.lerTexto(rotulo);
            List<Integer> ids = new ArrayList<>();
            boolean ok = true;
            for (String p : t.split("[,; ]+")) {
                if (p.isBlank()) continue;
                try {
                    ids.add(Integer.parseInt(p.trim()));
                } catch (NumberFormatException e) {
                    ok = false;
                }
            }
            if (ok && (!obrigatorio || !ids.isEmpty())) return ids;
            tela.erro("Informe um ou mais números separados por vírgula.");
        }
    }
}
