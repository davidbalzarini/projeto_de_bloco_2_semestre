package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.TemplateMensagem;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.repository.CampanhaRepository;
import br.infnet.comunicazap.repository.TemplateRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** UC02 · Gerenciar Templates de Mensagens (somente Gestor). */
@Service
public class TemplateService {

    private final TemplateRepository templates;
    private final CampanhaRepository campanhas;
    private final Clock relogio;

    public TemplateService(TemplateRepository templates, CampanhaRepository campanhas, Clock relogio) {
        this.templates = templates;
        this.campanhas = campanhas;
        this.relogio = relogio;
    }

    public List<TemplateMensagem> listar() {
        return templates.findAll();
    }

    public TemplateMensagem buscar(int id) {
        return templates.findById(id).orElseThrow(() -> new NaoEncontradoException("Template " + id + " não encontrado"));
    }

    public TemplateMensagem criar(Gestor gestor, String titulo, String texto) {
        LocalDateTime agora = LocalDateTime.now(relogio);
        return templates.save(new TemplateMensagem(0, titulo, texto, agora, agora, gestor.getId()));
    }

    public TemplateMensagem editar(int id, String titulo, String texto) {
        TemplateMensagem t = buscar(id);
        t.editar(titulo == null || titulo.isBlank() ? t.getTitulo() : titulo,
                texto == null || texto.isBlank() ? t.getTexto() : texto, LocalDateTime.now(relogio));
        return templates.save(t);
    }

    /** FA1: template vinculado a campanha agendada ou em execução não pode ser excluído. */
    public void excluir(int id) {
        buscar(id);
        List<Campanha> emUso = campanhasQueUsam(id);
        if (!emUso.isEmpty()) {
            String nomes = emUso.stream().map(c -> "#" + c.getId() + " " + c.getNome()).collect(Collectors.joining(", "));
            throw new RegraNegocioException("Template em uso pelas campanhas: " + nomes);
        }
        templates.delete(id);
    }

    public boolean estaEmUso(int templateId) {
        return !campanhasQueUsam(templateId).isEmpty();
    }

    private List<Campanha> campanhasQueUsam(int templateId) {
        return campanhas.findByTemplate(templateId).stream()
                .filter(c -> c.getStatus() == StatusCampanha.PENDENTE || c.getStatus() == StatusCampanha.EM_EXECUCAO)
                .toList();
    }
}
