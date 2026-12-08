package com.rodya.spring.proxy;

import org.springframework.cglib.proxy.Enhancer;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ProxyFactory {
    private final Map<Method, Method> resolved = new ConcurrentHashMap<>();

    // CGLIB
    public Object getCGLIBProxy(Object target, Map<Method, List<MethodInterceptor>> chains) {
        Class<?> targetClass = target.getClass();

        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(targetClass);
        enhancer.setClassLoader(targetClass.getClassLoader());
        // 两个MethodInterceptor不是一个东西
        enhancer.setCallback((org.springframework.cglib.proxy.MethodInterceptor) (obj, method, args, methodProxy) -> {
            List<MethodInterceptor> chain = chains.get(method);   // method 的 declaringClass 就是 Dog，直接命中
            // 未增强
            if (chain == null || chain.isEmpty()) {
                return method.invoke(target, args);
            }
            return new MethodInvocation(chain, target, method, args).proceed();
        });

        return enhancer.create();
    }

    public Object getProxy(Object target, Map<Method, List<MethodInterceptor>> chains) {
        Class<?> targetClass = target.getClass();
        Class<?>[] interfaces = targetClass.getInterfaces();
        if (interfaces.length == 0) {
            throw new IllegalStateException("JDK 代理需要接口: " + targetClass.getName());
        }
        return Proxy.newProxyInstance(targetClass.getClassLoader(), interfaces, (p, m, a) -> {
            // m 是接口方法，先映射回实现类方法，才能和 chains 的 key 对上
            Method impl = resolved.computeIfAbsent(m, k -> resolve(targetClass, k));
            List<MethodInterceptor> chain = chains.get(impl);
            if (chain == null || chain.isEmpty()) {
                return m.invoke(target, a);
            }
            return new MethodInvocation(chain, target, m, a).proceed();
        });
    }

    private static Method resolve(Class<?> targetClass, Method interfaceMethod) {
        try {
            return targetClass.getMethod(interfaceMethod.getName(), interfaceMethod.getParameterTypes());
        } catch (NoSuchMethodException e) {
            // 理论不可达：能进代理的接口方法，实现类里一定有 public 实现
            throw new IllegalStateException("找不到实现方法: " + interfaceMethod, e);
        }
    }

}
