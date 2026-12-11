package com.rodya.easyexcel;

import java.util.List;

/**
 * 分批上传的汇总响应，也是分批模式下的唯一响应形状。
 *
 * @param total         有效数据行数
 * @param success       成功入库的行数
 * @param failed        失败行数 = parseFailures.size() + Σ batchFailures.rowCount()
 * @param parseFailures 解析失败明细，按 Excel 行号升序；
 * @param batchFailures 入库失败明细，一批一条，按起始行号升序；
 */
public record ImportResult(int total, int success, int failed,
                           List<RowFailure> parseFailures,
                           List<BatchFailure> batchFailures) {

    /**
     * 解析失败：转换器在该行抛了异常，该行既没进批也没碰过事务。
     *
     * @param excelRow    1 基行号，直接对应 Excel 里看到的行
     * @param excelColumn 1 基列号
     * @param reason      失败原因
     * @param rawValue    出错单元格原始值，便于回显或生成错误文件
     */
    public record RowFailure(Integer excelRow, Integer excelColumn, String reason, String rawValue) {
    }

    /**
     * 入库失败：该批事务整体回滚，整批行都作废，故按批合并成一条。
     *
     * @param startRow 批内最小 Excel 行号
     * @param endRow   批内最大 Excel 行号
     * @param rowCount 该批实际失败行数；
     * @param reason   失败原因（根异常 message，缺省时退化成类名）
     */
    public record BatchFailure(Integer startRow, Integer endRow, int rowCount, String reason) {
    }
}
