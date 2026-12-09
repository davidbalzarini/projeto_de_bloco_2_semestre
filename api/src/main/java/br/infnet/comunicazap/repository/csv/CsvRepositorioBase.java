package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.repository.Repositorio;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Base dos repositórios em CSV: carrega o arquivo na memória ao iniciar e grava o arquivo inteiro
 * a cada alteração. Os métodos são synchronized porque a API e o Agendador rodam em threads diferentes.
 * Se a gravação falhar, a lista em memória é restaurada para não ficar diferente do arquivo.
 */
public abstract class CsvRepositorioBase<T> implements Repositorio<T> {

    private final Path arquivo;
    private final String cabecalho;
    private final List<T> itens = new ArrayList<>();
    private int ultimoId;

    protected CsvRepositorioBase(Path arquivo, String cabecalho) {
        this.arquivo = arquivo;
        this.cabecalho = cabecalho;
        for (String[] campos : CsvArquivo.ler(arquivo, cabecalho)) {
            T item = deLinha(campos);
            itens.add(item);
            ultimoId = Math.max(ultimoId, idDe(item));
        }
        if (!java.nio.file.Files.exists(arquivo)) CsvArquivo.escrever(arquivo, cabecalho, List.of());
    }

    protected abstract T deLinha(String[] campos);

    protected abstract String[] paraLinha(T item);

    protected abstract int idDe(T item);

    protected abstract void atribuirId(T item, int id);

    @Override
    public synchronized List<T> findAll() {
        return List.copyOf(itens);
    }

    @Override
    public synchronized Optional<T> findById(int id) {
        return itens.stream().filter(i -> idDe(i) == id).findFirst();
    }

    @Override
    public synchronized T save(T entidade) {
        List<T> copia = new ArrayList<>(itens);
        int idAnterior = ultimoId;
        try {
            colocar(entidade);
            gravar();
        } catch (RuntimeException e) {
            itens.clear();
            itens.addAll(copia);
            ultimoId = idAnterior;
            throw e;
        }
        return entidade;
    }

    @Override
    public synchronized void saveAll(List<T> entidades) {
        List<T> copia = new ArrayList<>(itens);
        int idAnterior = ultimoId;
        try {
            for (T e : entidades) colocar(e);
            gravar();
        } catch (RuntimeException e) {
            itens.clear();
            itens.addAll(copia);
            ultimoId = idAnterior;
            throw e;
        }
    }

    @Override
    public synchronized void delete(int id) {
        List<T> copia = new ArrayList<>(itens);
        itens.removeIf(i -> idDe(i) == id);
        try {
            gravar();
        } catch (RuntimeException e) {
            itens.clear();
            itens.addAll(copia);
            throw e;
        }
    }

    private void colocar(T entidade) {
        if (idDe(entidade) == 0) {
            atribuirId(entidade, ++ultimoId);
            itens.add(entidade);
            return;
        }
        for (int i = 0; i < itens.size(); i++) {
            if (idDe(itens.get(i)) == idDe(entidade)) {
                itens.set(i, entidade);
                return;
            }
        }
        itens.add(entidade);
        ultimoId = Math.max(ultimoId, idDe(entidade));
    }

    private void gravar() {
        List<T> ordenados = new ArrayList<>(itens);
        ordenados.sort(Comparator.comparingInt(this::idDe));
        List<String[]> linhas = new ArrayList<>();
        for (T item : ordenados) linhas.add(paraLinha(item));
        CsvArquivo.escrever(arquivo, cabecalho, linhas);
    }
}
