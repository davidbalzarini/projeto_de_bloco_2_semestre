package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.MensagemRequest;
import br.infnet.comunicazap.model.exception.NaoEncontradoException;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.WhatsAppService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** UC14 · Conectar WhatsApp da Empresa. */
@RestController
@RequestMapping("/api/whatsapp")
public class WhatsAppController {

    private final WhatsAppService whatsapp;
    private final AutenticacaoService autenticacao;

    public WhatsAppController(WhatsAppService whatsapp, AutenticacaoService autenticacao) {
        this.whatsapp = whatsapp;
        this.autenticacao = autenticacao;
    }

    @GetMapping("/status")
    public Map<String, Object> status(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirUsuario(auth);
        return whatsapp.status();
    }

    @PostMapping("/conexao")
    public Map<String, Object> conectar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirGestor(auth);
        return whatsapp.conectar();
    }

    @DeleteMapping("/conexao")
    public ResponseEntity<Void> desconectar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirGestor(auth);
        whatsapp.desconectar();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/qr")
    public Map<String, Object> qr(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirGestor(auth);
        return Map.of("valor", whatsapp.qrCode());
    }

    @GetMapping("/qr.png")
    public ResponseEntity<byte[]> qrPng(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirGestor(auth);
        byte[] png = whatsapp.qrCodePng();
        if (png == null) throw new NaoEncontradoException("QR code indisponível no momento");
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @PostMapping("/teste")
    public Map<String, Object> teste(@RequestHeader(value = "Authorization", required = false) String auth,
                                     @RequestBody MensagemRequest req) {
        autenticacao.exigirGestor(auth);
        return Map.of("idExterno", whatsapp.enviarTeste(req.telefone(), req.texto()));
    }
}
