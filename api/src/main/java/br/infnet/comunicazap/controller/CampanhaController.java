package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.CampanhaRequest;
import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.CampanhaService;
import br.infnet.comunicazap.service.ContatoService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** UC03 Agendar Disparo, UC06 Cancelar Envio Programado e acompanhamento dos envios. */
@RestController
@RequestMapping("/api/campanhas")
public class CampanhaController {

    private final CampanhaService campanhas;
    private final ContatoService contatos;
    private final AutenticacaoService autenticacao;

    public CampanhaController(CampanhaService campanhas, ContatoService contatos, AutenticacaoService autenticacao) {
        this.campanhas = campanhas;
        this.contatos = contatos;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<Campanha> listar(@RequestHeader(value = "Authorization", required = false) String auth,
                                 @RequestParam(required = false) StatusCampanha status) {
        autenticacao.exigirUsuario(auth);
        return campanhas.listar(status);
    }

    @GetMapping("/{id}")
    public Map<String, Object> detalhar(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @PathVariable int id) {
        autenticacao.exigirUsuario(auth);
        return campanhas.detalhar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Campanha agendar(@RequestHeader(value = "Authorization", required = false) String auth,
                            @RequestBody CampanhaRequest req) {
        return campanhas.agendar(autenticacao.exigirOperador(auth), req.nome(),
                req.templateId() == null ? 0 : req.templateId(), req.categoriaId(), req.regiao(),
                req.dataHoraAgendada(), req.intervaloSegundos());
    }

    @PostMapping("/{id}/cancelar")
    public Campanha cancelar(@RequestHeader(value = "Authorization", required = false) String auth,
                             @PathVariable int id) {
        return campanhas.cancelar(autenticacao.exigirUsuario(auth), id);
    }

    @GetMapping("/{id}/envios")
    public List<Map<String, Object>> envios(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @PathVariable int id) {
        autenticacao.exigirUsuario(auth);
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Envio e : campanhas.envios(id)) lista.add(contatos.detalharEnvio(e));
        return lista;
    }
}
