package com.rodya.easyexcel;

import com.alibaba.excel.EasyExcel;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.util.Collection;

public class DownLoadExcelReturnValueHandler implements HandlerMethodReturnValueHandler {
    /**
     * 方法上有注解，且返回值得是个集合
     */
    @Override
    public boolean supportsReturnType(MethodParameter returnType) {
        return returnType.hasMethodAnnotation(GetExcel.class) && Collection.class.isAssignableFrom(returnType.getParameterType());
    }
    // 官方示例的改写
    @Override
    public void handleReturnValue(@Nullable Object returnValue, MethodParameter returnType, ModelAndViewContainer mavContainer, NativeWebRequest webRequest) throws Exception {
        GetExcel excel = returnType.getMethodAnnotation(GetExcel.class);
        HttpServletResponse response = webRequest.getNativeResponse(HttpServletResponse.class);

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String template = excel.value();
        String excelName = analysisExcelName(template);
        String fileName = URLEncoder.encode(excelName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
        Class<?> excelType = findExcelType(returnType);
        EasyExcel.write(response.getOutputStream(), excelType).sheet("模板").doWrite((Collection) returnValue);
    }

    private String analysisExcelName(String template) {
        return template.replace("$date", System.currentTimeMillis() + "");
    }


    private Class<?> findExcelType(MethodParameter returnType) {
        Type genericParameterType = returnType.getGenericParameterType();
        return (Class<?>) ((ParameterizedType) genericParameterType).getActualTypeArguments()[0];
    }

}
