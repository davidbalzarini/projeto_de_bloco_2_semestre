package br.infnet.comunicazap.model.exception;

/** UC01 FA2: o telefone já existe na base. Carrega o id do contato existente para oferecer a atualização (UC05). */
public class ContatoDuplicadoException extends RegraNegocioException {
    private final int contatoExistenteId;

    public ContatoDuplicadoException(int contatoExistenteId, String nome) {
        super("Telefone já cadastrado para o contato #" + contatoExistenteId + " (" + nome + ")");
        this.contatoExistenteId = contatoExistenteId;
    }

    public int getContatoExistenteId() {
        return contatoExistenteId;
    }
}
