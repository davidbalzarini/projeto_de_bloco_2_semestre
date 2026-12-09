package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.model.exception.ContatoDuplicadoException;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.repository.CampanhaRepository;
import br.infnet.comunicazap.repository.ContatoRepository;
import br.infnet.comunicazap.repository.EnvioRepository;
import br.infnet.comunicazap.repository.EventoStatusRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** UC01 Cadastrar Contato, UC05 Atualizar Dados Cadastrais e UC04 Consultar Histórico de Interações. */
@Service
public class ContatoService {

    private final ContatoRepository contatos;
    private final CategoriaService categorias;
    private final EnvioRepository envios;
    private final EventoStatusRepository eventos;
    private final CampanhaRepository campanhas;
    private final Clock relogio;

    public ContatoService(ContatoRepository contatos, CategoriaService categorias, EnvioRepository envios,
                          EventoStatusRepository eventos, CampanhaRepository campanhas, Clock relogio) {
        this.contatos = contatos;
        this.categorias = categorias;
        this.envios = envios;
        this.eventos = eventos;
        this.campanhas = campanhas;
        this.relogio = relogio;
    }

    public List<Contato> listar(String busca) {
        return contatos.buscar(busca);
    }

    public Contato buscar(int id) {
        return contatos.findById(id).orElseThrow(() -> new NaoEncontradoException("Contato " + id + " não encontrado"));
    }

    /** UC01: valida (FA1), recusa telefone duplicado (FA2) e grava. */
    public Contato cadastrar(Usuario autor, String nome, String telefone, List<Integer> categoriaIds, String regiao) {
        Contato novo = new Contato(0, nome, telefone, regiao, categoriaIds, LocalDateTime.now(relogio),
                true, false, null, null, autor.getId(), null);
        categorias.validarExistem(novo.getCategoriaIds());
        contatos.findByTelefone(novo.getTelefone()).ifPresent(existente -> {
            throw new ContatoDuplicadoException(existente.getId(), existente.getNomeCompleto());
        });
        return contatos.save(novo);
    }

    /** UC05: edita os dados; FA1 (dados inválidos) mantém o cadastro anterior porque a validação vem antes. */
    public Contato atualizar(int id, String nome, String telefone, List<Integer> categoriaIds, String regiao,
                             Boolean ativo, Boolean optOut) {
        Contato c = buscar(id);
        String novoNome = nome == null || nome.isBlank() ? c.getNomeCompleto() : nome;
        String novoTel = telefone == null || telefone.isBlank() ? c.getTelefone() : telefone;
        List<Integer> novasCat = categoriaIds == null || categoriaIds.isEmpty() ? c.getCategoriaIds() : categoriaIds;
        String novaRegiao = regiao == null ? c.getRegiao() : regiao;
        categorias.validarExistem(novasCat);
        contatos.findByTelefone(novoTel).filter(o -> o.getId() != id).ifPresent(o -> {
            throw new ContatoDuplicadoException(o.getId(), o.getNomeCompleto());
        });
        c.atualizar(novoNome, novoTel, novasCat, novaRegiao);
        if (ativo != null) {
            if (ativo) c.reativar();
            else c.desativar();
        }
        if (Boolean.FALSE.equals(optOut)) c.removerOptOut();
        if (Boolean.TRUE.equals(optOut)) c.registrarOptOut(LocalDateTime.now(relogio));
        return contatos.save(c);
    }

    /** UC04: histórico do contato, com filtros opcionais de status e período (somente leitura). */
    public List<Map<String, Object>> historico(int contatoId, StatusEnvio status, LocalDate inicio, LocalDate fim) {
        buscar(contatoId);
        List<Map<String, Object>> linhas = new ArrayList<>();
        envios.findByContatoId(contatoId).stream()
                .filter(e -> status == null || e.getStatus() == status)
                .filter(e -> dentroDoPeriodo(e, inicio, fim))
                .sorted(Comparator.comparing(Envio::getId).reversed())
                .forEach(e -> linhas.add(detalharEnvio(e)));
        return linhas;
    }

    public Map<String, Object> detalharEnvio(Envio e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("campanhaId", e.getCampanhaId());
        m.put("contatoId", e.getContatoId());
        m.put("conteudo", e.getConteudo());
        m.put("status", e.getStatus());
        m.put("tentativas", e.getTentativas());
        m.put("dataHoraEnvio", e.getDataHoraEnvio());
        m.put("detalhe", e.getDetalhe());
        m.put("campanha", campanhas.findById(e.getCampanhaId()).map(Campanha::getNome).orElse("?"));
        m.put("contato", contatos.findById(e.getContatoId()).map(Contato::getNomeCompleto).orElse("?"));
        m.put("eventos", eventos.findByEnvioId(e.getId()));
        return m;
    }

    static boolean dentroDoPeriodo(Envio e, LocalDate inicio, LocalDate fim) {
        if (inicio == null && fim == null) return true;
        if (e.getDataHoraEnvio() == null) return false;
        LocalDate d = e.getDataHoraEnvio().toLocalDate();
        return (inicio == null || !d.isBefore(inicio)) && (fim == null || !d.isAfter(fim));
    }
}
