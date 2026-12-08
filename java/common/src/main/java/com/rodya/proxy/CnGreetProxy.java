package com.rodya.proxy;

import com.rodya.spi.CnGreeting;
import com.rodya.spi.Greeting;

import java.lang.reflect.Proxy;

public class CnGreetProxy {
    public static void main(String[] args) {
        Greeting target = new CnGreeting();
        System.out.println(Greeting.class.getClassLoader());
        Greeting proxy = (Greeting) Proxy.newProxyInstance(
                Greeting.class.getClassLoader(),
                new Class<?>[]{ Greeting.class },
                (p, method, a) -> {
                    long start = System.nanoTime();
                    try {
                        return method.invoke(target, a);   // 注意：是 target，不是 p
                    } catch (ReflectiveOperationException e) {
                        throw e.getCause();                 // 拆掉 InvocationTargetException
                    } finally {
                        System.out.printf("%s 耗时 %d us%n", method.getName(), (System.nanoTime() - start) / 1000);
                    }
                });

        System.out.println(proxy.greet("name"));
        System.out.println(proxy.getClass().getName());  // jdk.proxy1.$Proxy1
        System.out.println(proxy instanceof Greeting);   // true
    }
}
