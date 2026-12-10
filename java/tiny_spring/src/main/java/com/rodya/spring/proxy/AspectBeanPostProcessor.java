package com.rodya.spring.proxy;

import com.rodya.spring.*;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// 切面处理类
@Component
public class AspectBeanPostProcessor implements BeanPostProcessor, ApplicationContextAware,Ordered{
    private ApplicationContext context;
    private final Map<String, Object> earlyProxyReferences = new ConcurrentHashMap<>();

    /**
     * 循环依赖：1.提前代理，则存着rawBean，将代理类存入earlyIoc。2.生命周期最后将earlyIoc移到ioc
     * <P> 没有循环依赖：则正常生命周期，没存过rawBean，将代理类存入ioc
     */
    @Override
    public Object afterInitializeBean(Object bean,String beanName){
        if (earlyProxyReferences.remove(beanName) == bean) {
            return bean;
        }
        return wrapIfNecessary(bean, beanName);
    }

    private Object wrapIfNecessary(Object bean, String beanName) {
        Class<?> type = bean.getClass();
        // 1. 查看类是否需要代理
        // 1.1 是Aspect类本身  则跳过
        // BeanPostProcessor本身不会被代理因为注册代理类就写在BPP里！等代理处理器启动时也就意味这BPP早就注册完了。
        // 1.2 有无Aspect注册好的注解
        if (type.isAnnotationPresent(Aspect.class)) {
            return bean;
        }
        Map<Method, List<AopDefinition>> methodDefs = collect(type);   // 注意：改成返回值
        if (methodDefs.isEmpty()) {
            return bean;
        }

        // 2. 生成代理
        // CGLIB,实现起来方便点，用类即可。如果是proxy，用接口注入还要重构autowired机制
        // 2.1 只考虑Around before after的排序，不考虑Aop之间的排序
        // 2.2 将方法-aop定义表 构建成 方法-MethodInterceptor表
        Map<Method, List<MethodInterceptor>> chains = new HashMap<>();
        methodDefs.forEach((m, defs) -> chains.put(m, buildChain(defs)));
        return new ProxyFactory().getCGLIBProxy(bean, chains);
    }

    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) {
        Object proxy = wrapIfNecessary(bean, beanName);
        if (proxy != bean) {
            earlyProxyReferences.put(beanName, bean);
        }
        return proxy;
    }

    // key = 当前的方法
    // value = 被哪些切面修饰
    private Map<Method, List<AopDefinition>> collect(Class<?> type) {
        Map<Class<?>, List<AopDefinition>> aopMetaMap = context.getAopMetaMap();
        Map<Method, List<AopDefinition>> result = new HashMap<>();
        // 拿取类上的 @within
        List<AopDefinition> typeDefs = new ArrayList<>();
        for (Annotation a : type.getDeclaredAnnotations()) {
            for (AopDefinition def : aopMetaMap.getOrDefault(a.annotationType(), List.of())) {
                if (def.getScope() == AopDefinition.Scope.TYPE) typeDefs.add(def);
            }
        }
        // getMethods：public + 含继承，正好是能被代理的那些方法
        for (Method m : type.getMethods()) {
            List<AopDefinition> defs = new ArrayList<>(typeDefs);
            for (Annotation a : m.getAnnotations()) {
                for (AopDefinition def : aopMetaMap.getOrDefault(a.annotationType(), List.of())) {
                    if (def.getScope() == AopDefinition.Scope.METHOD) defs.add(def);
                }
            }
            if (!defs.isEmpty()) result.put(m, defs);
        }
        return result;
    }

    /**
     * 将AopDefinition转换成拦截器lambda捕获
     */
    private List<MethodInterceptor> buildChain(List<AopDefinition> defs) {
        // Kind 的声明顺序 NONE(0) < AROUND(1) < BEFORE(2) < AFTER(3)，
        // 天然就是 AROUND 包住 BEFORE，AFTER 兜在最里层的 finally 里
        defs.sort(Comparator.comparingInt(d -> d.getKind().ordinal()));
        List<MethodInterceptor> chain = new ArrayList<>(defs.size());

        for (AopDefinition def : defs) {
            // 切面实例从容器里拿，不能 new，否则切面里的依赖注入全丢
            Object aspect = context.getBean(def.getAspectBeanName());
            // 获取方法
            Method advice = def.getMethod();
            advice.setAccessible(true);
            // around 必须有入参，因为自己调一下proceed
            boolean wantsInvocation = advice.getParameterCount() == 1
                    && MethodInvocation.class.isAssignableFrom(advice.getParameterTypes()[0]);

            switch (def.getKind()) {
                case AROUND -> {
                    if (!wantsInvocation) {
                        throw new IllegalStateException("@Around 方法必须声明 MethodInvocation 参数: " + advice);
                    }
                    chain.add(mi -> advice.invoke(aspect, mi));
                }
                case BEFORE -> chain.add(mi -> {
                    advice.invoke(aspect);
                    return mi.proceed();
                });
                case AFTER -> chain.add(mi -> {
                    try {
                        return mi.proceed();
                    } finally {
                        advice.invoke(aspect);
                    }
                });
                default -> { }
            }
        }
        return chain;
    }

    @Override
    public void setApplicationContext(ApplicationContext context) {
        this.context = context;
    }


    @Override
    public int getOrder() {
        return LOWEST_PRECEDENCE;
    }
}
