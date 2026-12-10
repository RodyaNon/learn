package com.rodya.spring;


public interface BeanPostProcessor {

    default Object beforeInitializeBean(Object bean,String beanName){
        return bean;
    }

    default Object afterInitializeBean(Object bean,String beanName){ return bean; }

    /**
     * 循环依赖时提前暴露引用的钩子。
     * 只要改变了bean对象，都需要维护这个方法，否则循环依赖会出问题。
     */
    default Object getEarlyBeanReference(Object bean, String beanName) { return bean; }
}
