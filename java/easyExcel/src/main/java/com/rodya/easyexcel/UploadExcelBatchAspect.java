package com.rodya.easyexcel;

import com.alibaba.excel.EasyExcel;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 分批上传切面：@UploadExcel(batchSize > 0) 的方法由本切面驱动，
 * 「解析一批 -> 调一次业务方法 -> 继续解析」循环直到读完。
 *
 * <p> 由于@Transactional 与 @Aspect 默认都是最低优先级。我决定避免长事务，所以每个批次自己为一个事务
 */
@Aspect
@Component
@Order(100)
public class UploadExcelBatchAspect {

    private static final Logger LOGGER = LoggerFactory.getLogger(UploadExcelBatchAspect.class);

    public static final String FILE_ATTRIBUTE = UploadExcelBatchAspect.class.getName() + ".FILE";

    /**
     * 分批模式响应固定为 {@link ImportResult}。
     * 所以分批模式下方法应声明返回 Object 或 ImportResult（AOP 代理要能转回声明类型）。
     */
    @Around("@annotation(uploadExcel)")
    public Object around(ProceedingJoinPoint joinPoint, UploadExcel uploadExcel) throws Throwable {
        // 不启用分批处理
        if (uploadExcel.batchSize() == 0) {
            return joinPoint.proceed();
        }

        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();

        int paramIndex = findExcelDataParamIndex(method);
        Class<?> rowType = findRowType(method.getParameters()[paramIndex]);
        MultipartFile file = currentFile();

        Object[] template = joinPoint.getArgs().clone();

        List<ImportResult.BatchFailure> batchFailures = new ArrayList<>();
        int[] batchNo = {0};
        int[] successRows = {0};

        GenericReadListener<Object> listener = new GenericReadListener<>((batch, excelRows) -> {
            int no = ++batchNo[0];
            Object[] args = template.clone();
            args[paramIndex] = batch;
            try {
                // joinPoint 被 捕获，等着easyExcel调用。
                joinPoint.proceed(args);
                successRows[0] += batch.size();
            } catch (Throwable t) {
                Throwable cause = unwrap(t);
                String reason = rootMessage(cause);
                batchFailures.add(new ImportResult.BatchFailure(
                        first(excelRows), last(excelRows), excelRows.size(), reason));
                LOGGER.warn("导入批次失败，批号={} 行号={}~{}（共{}行）：{}",
                        no, first(excelRows), last(excelRows), excelRows.size(), reason);
            }
        }, uploadExcel.batchSize());

        EasyExcel.read(file.getInputStream(), rowType, listener).sheet().doRead();

        List<ImportResult.RowFailure> parseFailures = new ArrayList<>();
        for (GenericReadListener.RowError e : listener.getErrors()) {
            parseFailures.add(new ImportResult.RowFailure(e.excelRow(), e.excelColumn(), e.message(), e.rawValue()));
        }
        parseFailures.sort(Comparator.comparing(ImportResult.RowFailure::excelRow,
                Comparator.nullsLast(Comparator.<Integer>naturalOrder())));
        batchFailures.sort(Comparator.comparing(ImportResult.BatchFailure::startRow,
                Comparator.nullsLast(Comparator.<Integer>naturalOrder())));

        int parseFailed = parseFailures.size();
        int persistFailed = batchFailures.stream().mapToInt(ImportResult.BatchFailure::rowCount).sum();
        int failed = parseFailed + persistFailed;
        int total = listener.getTotalRows() + parseFailed;
        int success = successRows[0];

        if (total != success + failed) {
            LOGGER.error("导入对账异常：总量{} != 成功{} + 失败{}（解析{} + 入库{}）",
                    total, success, failed, parseFailed, persistFailed);
        }
        LOGGER.info("导入完成，共{}行：成功{}行，失败{}行（解析失败{}条，入库失败{}批共{}行）",
                total, success, failed, parseFailed, batchFailures.size(), persistFailed);
        return new ImportResult(total, success, failed, parseFailures, batchFailures);
    }

    private static String rootMessage(Throwable cause) {
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    private static Integer first(List<Integer> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }

    private static Integer last(List<Integer> rows) {
        return rows.isEmpty() ? null : rows.get(rows.size() - 1);
    }

    private static Throwable unwrap(Throwable t) {
        if (t instanceof RuntimeException && t.getCause() != null) {
            return t.getCause();
        }
        return t;
    }

    private static int findExcelDataParamIndex(Method method) {
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].isAnnotationPresent(ExcelData.class)) {
                return i;
            }
        }
        throw new IllegalStateException("分批模式方法缺少 @ExcelData 参数: " + method);
    }

    private static Class<?> findRowType(Parameter parameter) {
        return (Class<?>) ((ParameterizedType) parameter.getParameterizedType()).getActualTypeArguments()[0];
    }

    private static MultipartFile currentFile() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new IllegalStateException("非 Web 请求上下文，无法获取上传文件");
        }
        Object file = attributes.getRequest().getAttribute(FILE_ATTRIBUTE);
        if (file instanceof MultipartFile multipartFile) {
            return multipartFile;
        }
        throw new IllegalStateException("请求中缺少名为 file 的上传文件");
    }
}