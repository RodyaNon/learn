package com.rodya.spring;

import com.rodya.spring.proxy.AopDefinition;
import com.rodya.spring.proxy.Aspect;
import com.rodya.spring.web.Controller;
import com.rodya.spring.web.RequestMapping;
import com.rodya.spring.web.WebHandler;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.function.Supplier;

public class ApplicationContext {
    // bean 元信息
    private final Map<String,BeanDefinition> beanDefinitionMap = new HashMap<>();
    private final Map<String, Object> ioc = new HashMap<>();                    // 一级：成品
    private final Map<String, Object> earlyIoc = new HashMap<>();                  // 二级：已决定过的早期引用
    private final Map<String, Supplier<Object>> singletonFactories = new HashMap<>(); // 三级工厂：还没决定，一个返回的对象的表达式
    private final Set<String> creating = new LinkedHashSet<>();                    // 创建中，顺便当依赖链用
    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();
    private final boolean allowCircularReferences;
    // 注解元信息，key = 注解   value = 哪些切面方法操作他。
    private final Map<Class<?>,List<AopDefinition>> aopMetaMap = new HashMap<>();

    Map<String, WebHandler> handlerMap = new HashMap<>();
    // 1.扫包 2.筛选注解 3.处理成BeanDefinition 4.正式初始化Bean
    public ApplicationContext(String packageName) throws Exception {
        this(packageName, false);   // Spring Boot 2.6+：默认不解决环
    }

    public ApplicationContext(String packageName, boolean allowCircularReferences) throws Exception {
        this.allowCircularReferences = allowCircularReferences;
        initContext(packageName);
    }

    public void initContext(String packageName) throws Exception {
        scanPackage(packageName).stream().filter(this::canCreate).forEach(this::wrapper);
        // 初始化 Bean预处理器
        initializeBeanPostProcessor();
        // 初始化 切面元信息。我这里是偷懒实现，只考虑解析静态状况。也就是注解，不考虑execution等动态的。且实现细节上不太一样。
        /// Map<Annotation, List<AopDefinition>> 是 倒排索引：从 “注解” 反查切面。有 execution 之后没有键可用，就只能留一个平铺的 List，按 advisor → 目标 正向枚举。
        parseAspects();
        beanDefinitionMap.values().forEach(this::createBean);
        initHandlerMapping();
    }

    private void initializeBeanPostProcessor() {
        beanDefinitionMap.values().stream()
                .filter(bd -> BeanPostProcessor.class.isAssignableFrom(bd.getBeanType()))
                .map(this::createBean)
                .map((bean) -> (BeanPostProcessor) bean)
                .sorted(Comparator.comparingInt(bp ->
                        bp instanceof Ordered o ? o.getOrder() : Ordered.LOWEST_PRECEDENCE))
                .forEach(beanPostProcessors::add);
    }


    private void parseAspects() {
        for (BeanDefinition bd : beanDefinitionMap.values()) {
            Class<?> type = bd.getBeanType();
            if (!type.isAnnotationPresent(Aspect.class)) continue;
            // 如果是Aspect类，则构建 注解映射关系，注解类+其定义元信息。
            // 一个注解可以被多处使用，所以其元信息应当是个列表。
            for (Method m : type.getDeclaredMethods()) {
                AopDefinition ad = new AopDefinition(bd.getName(),m);
                // 为NONE则是没有注解，不是切面。
                if (ad.getKind() != AopDefinition.Kind.NONE) {
                    aopMetaMap.computeIfAbsent(ad.getAnnotationType(), k -> new ArrayList<>()).add(ad);
                }
            }
        }
    }


    protected Object createBean(BeanDefinition beanDefinition) {
        return getBean(beanDefinition.getName());
    }

    private Object doCreateBean(BeanDefinition beanDefinition) {
        String name = beanDefinition.getName();
        creating.add(name);
        try {

            Object bean = beanDefinition.getConstructor().newInstance();
            final Object rawBean = bean;

            // 三级缓存挂lambda
            // 其实原本aop是BPP的after上，现在把其挂在getEarly上，并包成lambda。
            singletonFactories.put(name, () -> getEarlyBeanReference(rawBean, name));

            /// 2.属性注入，如果不考虑aop，两层缓存即可，一层放未初始化完成的，一层放成品。但是说到底是一个对象，该层级的循环依赖是为了解决死循环现象
            // 一旦引入aop，aop带来一个现象就是对象会被替换，虽然循环依赖不会像之前那样出现直接死循环，但是会发现注入的对象是未代理的对象。(其实BPP的语义本就允许对象经过钩子时被替换，只不过最常见替换对象的是aop)
            // 首先我想到的就是替换法，登记下，等最后统一替换下不就行了。但是不好做，假设字段被@PostConstruct里的初始化使用的呢，还得专门去修改。
            // 其实spring的做法没有什么“技巧”，其实就是把所有方法打包，提前new出代理，但是由于链路复杂的加载时机总可能出点意外，所以还是决定让用户自己维护业务的依赖，而不是默认去解决这个烂摊子了。
            // 到spring boot2.6的时候就关闭了
            autowiredBean(bean,beanDefinition);
            // 3-6在 initializeBean 方法中
            bean = initializeBean(bean,beanDefinition);

            // 7.bean真正就绪
            // 如果发生循环依赖，则代理在earlyIoc中，
            Object earlyRef = earlyIoc.get(name);
            if (earlyRef != null) {
                if (bean == rawBean) {
                    bean = earlyRef;                    // after 阶段原样返回 → 换回代理
                } else if (bean != earlyRef) {
                    throw new IllegalStateException(
                            "bean 被包装了两次: " + name + " -> " + bean.getClass().getName());
                }
            }

            ioc.put(name, bean);
            // 8.销毁登记 略
            return bean;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            creating.remove(name);
            earlyIoc.remove(name);
            singletonFactories.remove(name);
        }
    }

    /**
     * 被Lambda包装，等遇到循环依赖的时候会被调用，提前new出代理类
     * <P>实际上就是把本来 BPP 写在after里的aop写进getEarlyBeanReference里使其能被提前调用，其实一个还很好理解，但多了就出现维护灾难
     * <P>因为BPP两个方法语义都允许对象被替换，而要走这个提前代理，也就意味着每个可能被提前代理的地方都需要处理，详见AspectBPP的写法
     * <P>另外 @lazy @DependsOn bean注册顺序都会改变加载机制，维护起来麻烦。倒不如在应用层就限制尽量不允许循环依赖。
     */
    private Object getEarlyBeanReference(Object bean, String beanName) {
        Object exposed = bean;
        for (BeanPostProcessor bpp : beanPostProcessors) {
            exposed = bpp.getEarlyBeanReference(exposed, beanName);
        }
        return exposed;
    }

    private Object initializeBean(Object bean, BeanDefinition beanDefinition) throws Exception {
        // 3.这里做 aware 注入，原理很简单就算调一下
        if (bean instanceof ApplicationContextAware aware) {
            aware.setApplicationContext(this);
        }
        // 4.BeanPostProcessor 前置初始化
        for (BeanPostProcessor beanPostProcessor : beanPostProcessors) {
            bean = beanPostProcessor.beforeInitializeBean(bean,beanDefinition.getName());
        }
        // 5.1 PostConstruct调用，实际上 PostConstruct被放到了 beforeInitializeBean里
        Method postConstructMethod = beanDefinition.getPostConstructMethod();
        if (postConstructMethod != null) {
            postConstructMethod.invoke(bean);
        }
        // 略 5.2 Initializing的afterPropertiesSet方法
        // 略 5.3 @Bean的initMethod

        // 6. BeanPostProcessor 后置初始化。Aop就做在这里面
        for (BeanPostProcessor beanPostProcessor : beanPostProcessors) {
            bean = beanPostProcessor.afterInitializeBean(bean,beanDefinition.getName());
        }
        return bean;
    }

    /**
     * 自动注入。只实现了字段注入
     */
    private void autowiredBean(Object bean, BeanDefinition beanDefinition) throws IllegalAccessException {
        for (Field autowiredField : beanDefinition.getAutowriedFields()) {
            autowiredField.setAccessible(true);
            autowiredField.set(bean,getBean(autowiredField.getType()));
        }
    }


    public Object getBean(String beanName) {
        if (beanName == null) return null;

        Object bean = ioc.get(beanName);  // 1.成品
        if (bean != null) return bean;

        bean = earlyIoc.get(beanName);   // 2.早期引用
        if (bean != null) return bean;

        Supplier<Object> factory = singletonFactories.get(beanName);   // 3. 获取创建lambda表达式
        if (factory != null) {
            if (!allowCircularReferences) {
                // 带上链路，比 StackOverflowError 好用一百倍
                throw new IllegalStateException(
                        "检测到循环依赖: " + String.join(" -> ", creating) + " -> " + beanName
                                + "（如需兼容，用 new ApplicationContext(包名, true) 打开）");
            }
            Object exposed = factory.get();      // 这一刻才决定：给 raw 还是给 proxy
            earlyIoc.put(beanName, exposed);     // 决定过了，以后谁来要都给这个
            singletonFactories.remove(beanName);
            return exposed;
        }

        BeanDefinition bd = beanDefinitionMap.get(beanName);
        return bd == null ? null : doCreateBean(bd);
    }

    private void initHandlerMapping() {
        for (BeanDefinition bd : beanDefinitionMap.values()) {
            Class<?> type = bd.getBeanType();
            if(!type.isAnnotationPresent(Controller.class)) continue;
            // 去原class拿，如果被代理，注解会被擦除。
            RequestMapping mapping = type.getAnnotation(RequestMapping.class);
            String classURL = mapping != null ? mapping.value() : "";
            // 经过完整生命周期的bean
            Object bean = getBean(bd.getName());
            Arrays.stream(type.getDeclaredMethods())
                    .filter(method -> method.isAnnotationPresent(RequestMapping.class))
                    .forEach(method -> {
                        RequestMapping requestMapping = method.getAnnotation(RequestMapping.class);
                        String key = classURL.concat(requestMapping.value());
                        WebHandler handler = new WebHandler(method,bean);
                        if(handlerMap.put(key, handler) != null) {
                            throw new RuntimeException("controller重复加载？？");
                        }
                    });
        }
    }

    public <T> T getBean(Class<T> beanType) {
        String beanName = this.beanDefinitionMap.values().stream()
                .filter(bd->beanType.isAssignableFrom(bd.getBeanType()))
                .map(BeanDefinition::getName)
                .findFirst()
                .orElse(null);
        return (T) getBean(beanName);
    }
    public <T> List<T> getBeans(Class<T> beanType) {
        return this.ioc.values().stream()
                .filter(bean->beanType.isAssignableFrom(bean.getClass()))
                .map(bean->(T) bean)
                .toList();
    }

    // 现在要把这个类定义 成 bean的初始文件，BeanDefinition-Bean 类似于 class-对象
    protected BeanDefinition wrapper(Class<?> type){
        BeanDefinition beanDefinition = new BeanDefinition(type);
        if (beanDefinitionMap.containsKey(beanDefinition.getName())) {
            throw new RuntimeException("bean already exists");
        }
        beanDefinitionMap.put(beanDefinition.getName(), beanDefinition);
        return beanDefinition;
    }

    // 筛选
    protected boolean canCreate(Class<?> type){
        return type.isAnnotationPresent(Component.class);
    }

    // 扫描包，加载类
    private List<Class<?>> scanPackage(String packageName) throws Exception {
        List<Class<?>> classList = new ArrayList<>();
        // /com%5crodya%5cspring
        URL resource = this.getClass().getClassLoader().getResource(packageName.replace(".", File.separator));
        // \com\rodya\spring
        Path path = Path.of(resource.toURI());
        Files.walkFileTree(path,new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                Path absolutePath = file.toAbsolutePath();
                if (absolutePath.toString().endsWith(".class")) {
                    // \com\rodya\spring\ApplicationContext$1.class
                    String replaceStr = absolutePath.toString().replace(File.separator, ".");
                    // .com.rodya.spring.ApplicationContext$1.class
                    int packageIndex = replaceStr.indexOf(packageName);
                    // com.rodya.spring.ApplicationContext$1
                    String className = replaceStr.substring(packageIndex, replaceStr.length() - ".class".length());
                    try {
                        classList.add(Class.forName(className));
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return classList;
    }
    public Map<Class<?>, List<AopDefinition>> getAopMetaMap() {
        return aopMetaMap;
    }

    public Map<String, BeanDefinition> getBeanDefinitionMap() {
        return beanDefinitionMap;
    }

    public Map<String, WebHandler> getHandlerMap() {
        return handlerMap;
    }
}
