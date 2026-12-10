package com.rodya.spring;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

// 既然交给容器，对象的构造器，属性的注入什么的都要规范的组织起来
// 且如果自动化装配必须考虑生命周期，getName时如果是没装配，还是没有。
public class BeanDefinition {

    private final String name;
    private final Constructor<?> constructor;
    private final Method postConstructorMethod;
    private final List<Field> autowiredFields;
    private final Class<?> beanType;

    public BeanDefinition(Class<?> type){
        Component component = type.getDeclaredAnnotation(Component.class);
        this.name = component.name().isEmpty() ? type.getSimpleName() : component.name();
        try {
            this.beanType = type;
            this.constructor = type.getConstructor();
            this.postConstructorMethod = Arrays.stream(type.getDeclaredMethods())
                    .filter(m -> m.isAnnotationPresent(PostConstruct.class))
                    .findFirst()
                    .orElse(null);
            this.autowiredFields = Arrays.stream(type.getDeclaredFields())
                    .filter(f -> f.isAnnotationPresent(Autowired.class))
                    .toList();
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public String getName(){
        return name;
    }

    public Constructor<?> getConstructor(){
        return constructor;
    }

    public Method getPostConstructMethod() throws NoSuchMethodException {
        return postConstructorMethod;
    }

    public List<Field> getAutowriedFields(){
        return autowiredFields;
    }

    public Class<?> getBeanType(){
        return beanType;
    }
}
