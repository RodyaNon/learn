package com.rodya.spring.web;

import java.lang.reflect.Method;

// 处理器 和 其处理路径绑定map映射关系。
public class WebHandler {

    private final Object controller;
    private final Method method;
    private final ResultType resultType;

    public WebHandler(Method method, Object controller) {
        this.method = method;
        this.controller = controller;
        this.resultType = resovleResultType(controller,method);
    }

    private ResultType resovleResultType(Object controller, Method method) {
        if (controller.getClass().isAnnotationPresent(ResponseBody.class) || method.isAnnotationPresent(ResponseBody.class)) {
            return ResultType.JSON;
        }
        if (method.getReturnType() == ModelAndView.class) {
            return ResultType.LOCAL;
        }
        return ResultType.HTML;
    }

    public Method getMethod() {
        return method;
    }

    public Object getController() {
        return controller;
    }
    public ResultType getResultType() {
        return resultType;
    }

    enum ResultType {
        JSON,HTML,LOCAL
    }
}
