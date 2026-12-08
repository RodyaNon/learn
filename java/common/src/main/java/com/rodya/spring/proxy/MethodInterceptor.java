package com.rodya.spring.proxy;

/**
 * 一开始我考虑用的是链式思路，但是round不好处理，review源码发现是偏算法实现的
 * <P> 其实很类似过滤器思路，MethodeInterceptor 相当于 Filter，MethodInvocation类似于FilterChains，但是不同的是Filter是硬编码，而这一套是灵活的Lambda捕获的思路。
 */
public interface MethodInterceptor {
    // MI沿着链触发，invoke同时持有MI，process回到MI链上。
    Object invoke(MethodInvocation mi)  throws Throwable;
}
