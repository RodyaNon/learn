package com.rodya.easyexcel;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.read.listener.PageReadListener;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public class UploadExcelArgumentResolver implements HandlerMethodArgumentResolver {
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(ExcelData.class) && parameter.hasMethodAnnotation(UploadExcel.class);
    }

    @Override
    public @Nullable Object resolveArgument(MethodParameter parameter, @Nullable ModelAndViewContainer mavContainer, NativeWebRequest webRequest, @Nullable WebDataBinderFactory binderFactory) throws Exception {
        UploadExcel uploadExcel = parameter.getMethodAnnotation(UploadExcel.class);
        // 分批模式，该参数在aop单独处理
        if (uploadExcel != null && uploadExcel.batchSize() > 0) {
            // 占位返回 null 前，把文件存进 request attribute 传给切面
            HttpServletRequest batchRequest = webRequest.getNativeRequest(HttpServletRequest.class);
            if (batchRequest instanceof MultipartRequest batchMultipart) {
                MultipartFile file = batchMultipart.getFile("file");
                if (file != null) {
                    batchRequest.setAttribute(UploadExcelBatchAspect.FILE_ATTRIBUTE, file);
                }
            }
            return null;
        }
        // 非分批模式，正常参数解析。
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request instanceof MultipartRequest multipartRequest) {
            MultipartFile file = multipartRequest.getFile("file");
            return EasyExcel.read(file.getInputStream(), findExcelType(parameter), null).sheet().doReadSync();
        }
        return null;
    }

    private Class<?> findExcelType(MethodParameter parameter) {
        Type genericParameterType = parameter.getGenericParameterType();
        return (Class<?>) ((ParameterizedType) genericParameterType).getActualTypeArguments()[0];
    }

}
