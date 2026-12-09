package br.infnet.comunicazap.service;

import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.mensageria.StatusConexao;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.util.Telefones;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/** UC14 · Conectar WhatsApp da Empresa (novo no TP4, MR01). */
@Service
public class WhatsAppService {

    private final ServicoMensageria mensageria;

    public WhatsAppService(ServicoMensageria mensageria) {
        this.mensageria = mensageria;
    }

    public Map<String, Object> status() {
        StatusConexao s = mensageria.statusConexao();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", s);
        m.put("numero", s == StatusConexao.CONECTADO ? mensageria.numeroConectado() : null);
        m.put("provedor", mensageria.nome());
        return m;
    }

    /** Passos 1 a 3: inicia a sessão e devolve o QR code quando o WhatsApp pede a leitura. */
    public Map<String, Object> conectar() {
        mensageria.conectar();
        return status();
    }

    public String qrCode() {
        StatusConexao s = mensageria.statusConexao();
        if (s == StatusConexao.CONECTADO) throw new RegraNegocioException("O WhatsApp já está conectado");
        if (s != StatusConexao.AGUARDANDO_QR)
            throw new RegraNegocioException("Ainda não há QR code disponível (status: " + s + "). Aguarde alguns segundos.");
        String qr = mensageria.qrCode();
        if (qr == null) throw new RegraNegocioException("QR code ainda não gerado. Tente novamente em instantes.");
        return qr;
    }

    public byte[] qrCodePng() {
        return mensageria.qrCodePng();
    }

    public void desconectar() {
        mensageria.desconectar();
    }

    /** Passo 5: mensagem de teste para confirmar que a conexão funciona. */
    public String enviarTeste(String telefone, String texto) {
        if (mensageria.statusConexao() != StatusConexao.CONECTADO)
            throw new RegraNegocioException("Conecte o WhatsApp antes de enviar o teste");
        String numero = Telefones.normalizar(telefone);
        if (!Telefones.valido(numero)) throw new RegraNegocioException("Telefone inválido");
        String destino = mensageria.resolverDestino(numero)
                .orElseThrow(() -> new RegraNegocioException("Este número não tem WhatsApp"));
        String msg = texto == null || texto.isBlank() ? "Teste de conexão do Comunica Zap ✅" : texto;
        return mensageria.enviar(destino, msg);
    }
}
