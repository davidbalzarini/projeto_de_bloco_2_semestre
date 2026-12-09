package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.CategoriaInteresse;
import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.model.ImportacaoPlanilha;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.repository.CategoriaRepository;
import br.infnet.comunicazap.repository.ContatoRepository;
import br.infnet.comunicazap.repository.ImportacaoRepository;
import br.infnet.comunicazap.repository.csv.CsvArquivo;
import br.infnet.comunicazap.util.Telefones;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** UC09 · Importar Contatos via Planilha (prévia + confirmação). Linhas inválidas não interrompem as válidas (FA1). */
@Service
public class ImportacaoService {

    private final ContatoRepository contatos;
    private final CategoriaRepository categorias;
    private final ImportacaoRepository importacoes;
    private final Clock relogio;

    public ImportacaoService(ContatoRepository contatos, CategoriaRepository categorias,
                             ImportacaoRepository importacoes, Clock relogio) {
        this.contatos = contatos;
        this.categorias = categorias;
        this.importacoes = importacoes;
        this.relogio = relogio;
    }

    /** Passos 2 e 3: valida o arquivo e devolve a prévia (válidos e rejeitados), sem gravar nada. */
    public Map<String, Object> previa(Usuario operador, String nomeArquivo, String conteudo) {
        Resultado r = processar(operador, nomeArquivo, conteudo);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nomeArquivo", nomeArquivo);
        m.put("totalLinhas", r.importacao.getTotalLinhas());
        m.put("validos", r.validos);
        m.put("rejeitadas", r.importacao.getLinhasRejeitadas());
        return m;
    }

    /** Passos 4 e 5: grava os contatos válidos e registra a importação. */
    public ImportacaoPlanilha confirmar(Usuario operador, String nomeArquivo, String conteudo) {
        Resultado r = processar(operador, nomeArquivo, conteudo);
        if (r.validos.isEmpty())
            throw new RegraNegocioException("Nenhuma linha válida para importar. Corrija a planilha e tente novamente.");
        ImportacaoPlanilha imp = importacoes.save(r.importacao);
        List<Contato> novos = new ArrayList<>();
        LocalDateTime agora = LocalDateTime.now(relogio);
        for (Contato c : r.validos) {
            novos.add(new Contato(0, c.getNomeCompleto(), c.getTelefone(), c.getRegiao(), c.getCategoriaIds(),
                    agora, true, false, null, null, operador.getId(), imp.getId()));
        }
        contatos.saveAll(novos);
        imp.confirmar(novos.size());
        importacoes.save(imp);
        return imp;
    }

    public List<ImportacaoPlanilha> listar() {
        return importacoes.findAll();
    }

    private Resultado processar(Usuario operador, String nomeArquivo, String conteudo) {
        ImportacaoPlanilha imp = new ImportacaoPlanilha(0, nomeArquivo, LocalDateTime.now(relogio), 0, 0,
                List.of(), operador.getId(), false);
        if (conteudo == null || conteudo.isBlank()) throw new RegraNegocioException("Arquivo vazio");
        String texto = conteudo.replace("﻿", "");
        String primeiraLinha = texto.lines().findFirst().orElse("");
        String sep = imp.validarFormato(primeiraLinha);
        List<List<String>> registros = CsvArquivo.parse(texto, sep.charAt(0));
        Set<String> telefonesNoArquivo = new HashSet<>();
        List<Contato> validos = new ArrayList<>();
        for (int i = 1; i < registros.size(); i++) {
            List<String> campos = registros.get(i);
            if (campos.stream().allMatch(String::isBlank)) continue;
            imp.contarLinha();
            int numeroLinha = i + 1;
            String original = String.join(sep, campos);
            try {
                String nome = campos.size() > 0 ? campos.get(0) : "";
                String tel = campos.size() > 1 ? campos.get(1) : "";
                String cats = campos.size() > 2 ? campos.get(2) : "";
                String regiao = campos.size() > 3 ? campos.get(3) : "";
                List<Integer> ids = new ArrayList<>();
                for (String nomeCat : cats.split("[|/]")) {
                    if (nomeCat.isBlank()) continue;
                    Optional<CategoriaInteresse> cat = categorias.findByNome(nomeCat.trim());
                    if (cat.isEmpty()) throw new RegraNegocioException("categoria '" + nomeCat.trim() + "' não existe");
                    ids.add(cat.get().getId());
                }
                Contato c = new Contato(0, nome, tel, regiao, ids, null, true, false, null, null, operador.getId(), null);
                String chave = Telefones.chaveComparacao(c.getTelefone());
                if (!telefonesNoArquivo.add(chave)) throw new RegraNegocioException("telefone repetido no arquivo");
                if (contatos.findByTelefone(c.getTelefone()).isPresent())
                    throw new RegraNegocioException("telefone já cadastrado na base");
                validos.add(c);
            } catch (RegraNegocioException e) {
                imp.rejeitarLinha(numeroLinha, original, e.getMessage());
            }
        }
        return new Resultado(imp, validos);
    }

    private record Resultado(ImportacaoPlanilha importacao, List<Contato> validos) {
    }
}
