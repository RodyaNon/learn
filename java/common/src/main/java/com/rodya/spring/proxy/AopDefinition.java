package com.rodya.spring.proxy;

import lombok.Data;
import java.lang.reflect.Method;

// == spring Advisor  Aop元信息
@Data
public class AopDefinition {
    String  aspectBeanName;
    Method method;
    Class<?> annotationType;
    Scope scope;
    // 0.无注解 1.around 2.before 3.after
    Kind kind = Kind.NONE;

    public enum Scope {
        METHOD,
        TYPE
    }
    public enum Kind {
        NONE,
        AROUND,
        BEFORE,
        AFTER
    }

    public AopDefinition(String aspectBeanName, Method method) {
        this.aspectBeanName = aspectBeanName;
        this.method = method;
        parseAnnotation();
    }

    public void parseAnnotation()  {
        Around around = method.getDeclaredAnnotation(Around.class);
        Before before = method.getDeclaredAnnotation(Before.class);
        After after = method.getDeclaredAnnotation(After.class);
        if (around != null) {
            parse(around.value());
            kind = Kind.AROUND;
        }
        if (before != null) {
            parse(before.value());
            kind = Kind.BEFORE;
        }
        if (after != null) {
            parse(after.value());
            kind = Kind.AFTER;
        }
    }

    private void parse(String expression) {
        String annotationName = "";
        if (expression.startsWith("@annotation(")) {
            scope = Scope.METHOD;
            annotationName = expression
                    .substring("@annotation(".length(), expression.length() - 1)
                    .trim();
        }
        if (expression.startsWith("@within(")) {
            scope = Scope.TYPE;
            annotationName = expression
                    .substring("@within(".length(), expression.length() - 1)
                    .trim();
        }

        try {
            annotationType = Class.forName(annotationName);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("切点里的注解不存在: " + annotationName, e);
        }

    }

}
