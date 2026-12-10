package com.rodya.spring.proxy;

import java.lang.reflect.Method;
import java.util.List;

public class MethodInvocation {
    private final List<MethodInterceptor> chains;
    private final Object target;
    private final Method method;
    private final Object[] args;
    private int pos = -1;


    public MethodInvocation(List<MethodInterceptor> chains, Object target, Method method, Object[] args) {
        this.chains = chains;
        this.target = target;
        this.method = method;
        this.args = args;
    }
    // 核心方法，配合invoke
    public Object proceed() throws Throwable {
        if (++pos == chains.size()) {
            return method.invoke(target,args);
        }
        return chains.get(pos).invoke(this);
    }

    public Method getMethod() {
        return method;
    }
    public Object getThis() {
        return target;
    }

    public Object[] getArgs() {
        return args;
    }


}
