package br.infnet.comunicazap.mensageria;

import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.util.Telefones;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Implementação simulada (mock) da API de mensageria, para demonstrar o sistema sem um celular conectado.
 * Ativada com mensageria=simulado no config.properties.
 * Regras do simulador: números terminados em 0000 "não têm WhatsApp"; cerca de 1 em 10 mensagens falha;
 * as demais recebem ENTREGUE em 2 s e LIDO em 5 s.
 */
public class ServicoMensageriaSimulado implements ServicoMensageria {

    private final ScheduledExecutorService eventos = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "simulador-mensageria");
        t.setDaemon(true);
        return t;
    });
    private final Random random = new Random();
    private volatile StatusConexao status = StatusConexao.DESCONECTADO;
    private volatile OuvinteMensageria ouvinte;

    @Override
    public String nome() {
        return "Simulador (sem WhatsApp real)";
    }

    @Override
    public void registrarOuvinte(OuvinteMensageria ouvinte) {
        this.ouvinte = ouvinte;
    }

    @Override
    public StatusConexao statusConexao() {
        return status;
    }

    @Override
    public String numeroConectado() {
        return status == StatusConexao.CONECTADO ? "5521900000000" : null;
    }

    @Override
    public void conectar() {
        if (status == StatusConexao.CONECTADO) return;
        status = StatusConexao.AGUARDANDO_QR;
        eventos.schedule(() -> status = StatusConexao.CONECTADO, 8, TimeUnit.SECONDS);
    }

    @Override
    public String qrCode() {
        return status == StatusConexao.AGUARDANDO_QR ? "SIMULADO-" + UUID.randomUUID() : null;
    }

    @Override
    public byte[] qrCodePng() {
        return null;
    }

    @Override
    public void desconectar() {
        status = StatusConexao.DESCONECTADO;
    }

    @Override
    public Optional<String> resolverDestino(String telefone) {
        String n = Telefones.normalizar(telefone);
        if (n.endsWith("0000")) return Optional.empty();
        return Optional.of(n + "@c.us");
    }

    @Override
    public String enviar(String destino, String texto) {
        if (status != StatusConexao.CONECTADO) throw new FalhaComunicacaoException("Simulador desconectado");
        String id = "true_" + destino + "_SIM" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        boolean falha = random.nextInt(10) == 0;
        if (falha) {
            agendar(id, StatusEnvio.FALHA, "Falha simulada de entrega", 2);
        } else {
            agendar(id, StatusEnvio.ENTREGUE, null, 2);
            agendar(id, StatusEnvio.LIDO, null, 5);
        }
        return id;
    }

    private void agendar(String id, StatusEnvio s, String detalhe, int segundos) {
        eventos.schedule(() -> {
            OuvinteMensageria o = ouvinte;
            if (o != null) o.aoReceberStatus(id, s, detalhe);
        }, segundos, TimeUnit.SECONDS);
    }

    /** Simula a chegada de uma mensagem de um cliente (usado na demonstração do descadastro). */
    public void simularMensagemRecebida(String telefone, String texto) {
        OuvinteMensageria o = ouvinte;
        if (o != null) o.aoReceberMensagem(Telefones.normalizar(telefone) + "@c.us", texto);
    }

    @Override
    public Optional<String> telefoneDoRemetente(String remetente) {
        return Optional.of(Telefones.deChatId(remetente));
    }
}
