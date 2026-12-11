package com.rodya.spring.web;

import com.alibaba.fastjson2.JSONObject;
import com.rodya.spring.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 分发请求，交给tomcat
/**
 * 存在一个生命周期问题，一开始不考虑aop这里直接是个BPP，用after钩子去做mapping映射。引入aop但是发现aop失效，
 * 一开始我以为时BPP顺序原因，引入Ordered，但发现还是有问题，aop肯定是在最后的，也就是Dispatch拿到的bean是
 * 原来的未代理的bean，也就出现了aop失效的现象
 * <P> 第一解决思路就是把handlerMap的value换成BeanName，然后每次去容器里根据name拿即可，这样ioc初始化完，
 * 拿到的肯定是正确的。但是还是没有完全解决生命周期，假设我们的controller被某个优先级更高的BPP注入，也就意味
 * 着链上还没有做映射的BPP controller就做好了，也就被跳过了。所以还是得等到结束时解析元类注解然后和最后的成品
 * bean建立映射关系。
 * <P> 这个mapping解析本来就不该放在BPP里被处理。在mapping里我们要做两件事，1.解析原类上的注解，2.将其和可
 * 能已经擦除注解的代理类关联。所以最后放在了ApplicationContext的initHandlerMapping里。
 */
@Component
public class DispatchServlet extends HttpServlet implements ApplicationContextAware {
    Map<String, WebHandler> handlerMap;

    private static final Pattern PATTERN = Pattern.compile("rodya\\{(.*?)}");

    /**
     * 初始化handlerMap在ApplicationContext的initHandlerMapping里
     * <P> 且在正经dispatch里这里是Adapter的活，如何解析参数，如何处理返回值都可以做成拓展点。一旦设计可拓展，框架钩子，就要解决与考虑顺序问题。
     */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 1. 找处理器
        WebHandler handler = findHandler(req);
        if (handler == null) {
            resp.setContentType("text/html;charset=utf-8");
            resp.getWriter().write("<h1>404 找不到资源！</h1> <br> " + req.getRequestURL().toString());
            return;
        }
        Object controller = handler.getController();
        // 解析字段
        Object[] args = resolveArgs(req,handler.getMethod());
        try {
            Object result = handler.getMethod().invoke(controller,args);
            // 根据注解或者返回类型推断返回资源。
            // 前后端分离的大环境下只有json是常用的
            switch (handler.getResultType()) {
                case HTML -> {
                    resp.setContentType("text/html;charset=utf-8");
                    resp.getWriter().write(result.toString());
                }
                case JSON -> {
                    resp.setContentType("application/json;charset=utf-8");
                    resp.getWriter().write(JSONObject.toJSONString(result));
                }
                case LOCAL -> {
                    ModelAndView mv = (ModelAndView) result;
                    String view = mv.getView();
                    InputStream requestStream = this.getClass().getClassLoader().getResourceAsStream(view);
                    try (requestStream) {
                        String html = new String(requestStream.readAllBytes());
                        html = renderTemplate(html,mv.getContext());
                        resp.setContentType("text/html;charset=utf-8");
                        resp.getWriter().write(html);
                    }
                }
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    /**
     * 由于直接解析字段parameter.getName()，字段名为arg0，arg1，所以要加上注解，输入我们http请求里的字段。
     * <P> 但是如果想实现自动解析，我觉得保证顺序将字段按顺序赋值即可。
     */
    private Object[] resolveArgs(HttpServletRequest req, Method method) {
        Parameter[] parameters = method.getParameters();
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            String value = null;
            RequestParam param = parameter.getAnnotation(RequestParam.class);
            if (param != null) {
                value = req.getParameter(param.value());
            } else {
                value = req.getParameter(parameter.getName());
            }
            Class<?> parameterType = parameter.getType();
            if (String.class.isAssignableFrom(parameterType)) {
                args[i] = value;
            }else if (Integer.class.isAssignableFrom(parameterType)) {
                args[i] = Integer.parseInt(value);
            }else  {
                args[i] = null;
            }
        }
        return args;
    }

    private WebHandler findHandler(HttpServletRequest req) {
        return handlerMap.get(req.getRequestURI());
    }

    private String renderTemplate(String template, Map<String, String> context) {
        Matcher matcher = PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = context.getOrDefault(key,"");
            matcher.appendReplacement(sb,Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    @Override
    public void setApplicationContext(ApplicationContext context) {
        handlerMap = context.getHandlerMap();
    }
}
