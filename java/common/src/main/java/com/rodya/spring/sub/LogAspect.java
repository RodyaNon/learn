package com.rodya.spring.sub;

import com.rodya.spring.Component;
import com.rodya.spring.proxy.*;

@Aspect
@Component
public class LogAspect {

    @Around("@annotation(com.rodya.spring.sub.Log)")
    public Object around(MethodInvocation mi) throws Throwable {
        System.out.println("LogAspect.around() 前");
        Object ret = mi.proceed();
        System.out.println("LogAspect.around() 后");
        return ret;
    }
    @Around("@within(com.rodya.spring.sub.Log)")
    public Object typeAround(MethodInvocation mi) throws Throwable {
        System.out.println("LogAspect.around() 前");
        Object ret = mi.proceed();
        System.out.println("LogAspect.around() 后");
        return ret;
    }

    @Before("@annotation(com.rodya.spring.sub.Log)")
    public void before() {
        System.out.println("LogAspect.before()");
    }

    @After("@annotation(com.rodya.spring.sub.Log)")
    public void after() {
        System.out.println("LogAspect.after()");
    }
}
