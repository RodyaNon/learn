package com.rodya.spring;

/**
 * 为什么BPP选择接口体系排序而非注解？
 * <P> 因为无论jdk proxy还是cglib都会丢失注解，如果AopBPP初始化完成后则后续的BPP都带aop的after方法，如果有注解，被处理成代理类，那也就意味着排序注解会丢失。
 * <P> 还因为 接口是jvm原生能力，其不依托于spring的环境启动，这最符合spring启动首先进入的BPP。
 */
public interface Ordered {
    int HIGHEST_PRECEDENCE = Integer.MIN_VALUE;
    int LOWEST_PRECEDENCE = Integer.MAX_VALUE;

    int getOrder();
}
