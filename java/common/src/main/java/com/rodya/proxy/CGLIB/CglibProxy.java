package com.rodya.proxy.CGLIB;

import com.rodya.spi.CnGreeting;
import org.springframework.cglib.proxy.Enhancer;
import org.springframework.cglib.proxy.MethodInterceptor;

public class CglibProxy {
    public static void main(String[] args){
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(CnGreeting.class);
        enhancer.setCallback((MethodInterceptor) (obj, method, arg, proxy) -> {
            System.out.println("before " + method.getName());
            return proxy.invokeSuper(obj, arg);   // 调父类原方法，不能 invoke(obj, ...) 否则递归
        });
        CnGreeting proxy = (CnGreeting) enhancer.create();
        proxy.greet("hello");
        System.out.println(proxy.getClass().getName());
    }
}
