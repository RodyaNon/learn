package com.rodya.spi;

import java.util.ServiceLoader;

/**
 * spi:service provider Interface。服务提供发现机制，spring可以采用bean，配置类来注册管理。其更原始简单的动态管理与拓展就是spi。dubbo内部的动态注册技术就是spi。
 * <br>
 * <br>其实让框架灵活调用自己的方法最简单的方式就是留接口，留重写点。让用户手动组装，比如netty，继承实现后，new传入就可以。那为什么要spi或者spring这种容器式的发现方式呢？
 * <br>
 * <br>我问ai为什么dubbo采用spi的时候，大概回答是当写框架不知道第三方依赖。但是我们知道jdk，netty本身都有很多拓展点，也没有采用什么服务发现机制，都是我们手动装配即可。
 *<br>
 * <br>最后我的判断是1.spring还是spi都可以配合动态配置中心来动态修改服务状态，手动也可以实现，但是要几乎重构整个架构，且最后发现还是得利用spi机制方便点。
 * <br>2.框架的定位，spring dubbo都是“固定式框架”比如spring，的dispatchServlet,先mapping 再adapter，再拦截器，拓展点由bean和配置类注册进去。而netty这种其实没有固定顺序，完全由自己编写装配，是一个更基础的工具箱，虽然框定了实现。
 */
public class SpiDemo {
    // META-INF/services/com.rodya.spi.Greeting
    public static void main(String[] args) {
        String in = "en";
        for(Greeting greeting : ServiceLoader.load(Greeting.class)) {
            if(greeting.name().equals(in)) {
                System.out.println(greeting.greet("rodya"));
                break;
            }
        }
    }
}
