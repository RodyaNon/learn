package com.rodya.easyexcel;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.alibaba.excel.read.listener.ReadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 本质是用 lambda 捕获业务方法，等存够 batchSize 触发业务方法，并传入 buffer。
 */
public class GenericReadListener<T> implements ReadListener<T> {

    @FunctionalInterface
    public interface ExcelBatchConsumer<T> {
        void accept(List<T> rows, List<Integer> excelRows);
    }

    private final ExcelBatchConsumer<T> consumer;

    private final int batchSize;

    private List<T> buffer;

    private List<Integer> bufferExcelRows;

    private int totalRows;

    private final List<RowError> errors = new ArrayList<>();

    public GenericReadListener(Consumer<List<T>> consumer, int batchSize) {
        this((rows, excelRows) -> consumer.accept(rows), batchSize);
        Objects.requireNonNull(consumer, "consumer 不能为空");
    }

    public GenericReadListener(ExcelBatchConsumer<T> consumer, int batchSize) {
        this.consumer = Objects.requireNonNull(consumer, "consumer 不能为空");
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize 必须大于 0");
        }
        this.batchSize = batchSize;
        this.buffer = new ArrayList<>(batchSize);
        this.bufferExcelRows = new ArrayList<>(batchSize);
    }

    @Override
    public void invoke(T data, AnalysisContext context) {
        buffer.add(data);
        bufferExcelRows.add(toExcelRow(context.readRowHolder().getRowIndex()));
        totalRows++;
        if (buffer.size() >= batchSize) {
            flush();
        }
    }

    private void flush() {
        List<T> batch = buffer;
        List<Integer> excelRows = bufferExcelRows;
        buffer = new ArrayList<>(batchSize);
        bufferExcelRows = new ArrayList<>(batchSize);
        consumer.accept(batch, excelRows);
    }

    private static Integer toExcelRow(Integer rowIndex) {
        return rowIndex == null ? null : rowIndex + 1;
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        if (!buffer.isEmpty()) {
            flush();
        }
    }

    // 异常策略
    @Override
    public void onException(Exception exception, AnalysisContext context) throws Exception {
        if (exception instanceof ExcelDataConvertException e) {
            errors.add(new RowError(
                    toExcelRow(e.getRowIndex()),
                    toExcelColumn(e.getColumnIndex()),
                    rawValue((ReadCellData<?>) e.getCellData()),
                    e.getMessage()));
            return;
        }
        throw exception;
    }

    private static Integer toExcelColumn(Integer columnIndex) {
        return columnIndex == null ? null : columnIndex + 1;
    }

    private static String rawValue(ReadCellData<?> cellData) {
        if (cellData == null || cellData.getType() == null) {
            return null;
        }
        return switch (cellData.getType()) {
            case STRING, DIRECT_STRING, ERROR -> cellData.getStringValue();
            case NUMBER -> cellData.getNumberValue() == null ? null : cellData.getNumberValue().toPlainString();
            case BOOLEAN -> cellData.getBooleanValue() == null ? null : cellData.getBooleanValue().toString();
            case EMPTY -> null;
            case DATE -> null;
            case RICH_TEXT_STRING -> null;
        };
    }

    public List<RowError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public int getTotalRows() {
        return totalRows;
    }

    public record RowError(Integer excelRow, Integer excelColumn, String rawValue, String message) {
    }
}