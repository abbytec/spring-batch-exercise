package com.abbytec.batch.batch.reader;

import com.abbytec.batch.application.ports.out.RawProductReader;
import com.abbytec.batch.domain.models.RawProduct;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemStreamException;
import org.springframework.batch.infrastructure.item.ItemStreamReader;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RawProductItemReader implements ItemStreamReader<RawProduct> {

    private static final int PAGE_SIZE = 500;
    private static final String KEY_PAGE = "rawProduct.currentPage";

    private final RawProductReader rawProductReader;

    private int currentPage = 0;
    private List<RawProduct> buffer = new ArrayList<>();

    // ------------------------------------------------------------------
    // ItemStreamReader — gestión de estado para restart
    // ------------------------------------------------------------------

    /**
     * Se llama al iniciar (o reiniciar) el Step.
     * Si hay un ExecutionContext previo (restart), restaura la página
     * desde donde había quedado el job anterior.
     */
    @Override
    public void open(ExecutionContext executionContext) throws ItemStreamException {
        if (executionContext.containsKey(KEY_PAGE)) {
            currentPage = executionContext.getInt(KEY_PAGE);
        }
    }

    /**
     * Se llama después de cada commit de chunk.
     * Persiste la página actual para poder retomarla si el job falla.
     */
    @Override
    public void update(ExecutionContext executionContext) throws ItemStreamException {
        executionContext.putInt(KEY_PAGE, currentPage);
    }

    /**
     * Se llama al finalizar el Step (con éxito o con error).
     * Limpia el estado en memoria.
     */
    @Override
    public void close() throws ItemStreamException {
        buffer.clear();
        currentPage = 0;
    }

    // ------------------------------------------------------------------
    // Lectura — un item por vez con buffer interno de páginas
    // ------------------------------------------------------------------

    /**
     * Spring Batch llama a este método repetidamente, de a un item por vez.
     * Internamente trabaja con páginas para no ir a la BD en cada llamado.
     * Devuelve null cuando no hay más datos → señal de fin para el Step.
     */
    @Override
    public RawProduct read() {
        if (buffer.isEmpty()) {
            buffer = new ArrayList<>(rawProductReader.findPage(currentPage++, PAGE_SIZE));
        }
        return buffer.isEmpty() ? null : buffer.remove(0);
    }
}