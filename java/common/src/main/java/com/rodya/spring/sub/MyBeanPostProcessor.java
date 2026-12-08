package com.rodya.spring.sub;

import com.rodya.spring.BeanPostProcessor;
import com.rodya.spring.Component;

@Component
public class MyBeanPostProcessor implements BeanPostProcessor {
    @Override
    public Object beforeInitializeBean(Object bean, String beanName) {
        return bean;
    }
}
