package com.rodya;

import java.util.function.Function;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

// todo
/**
 * 这里是AgentScope java的一个小错误，也是使用Mono.using，其中间使用的是 resource -> { inner.apply(resource); },
 * 本质就是多套了一个lambda，虽然没有任何bug，但是是一个写法小错误，如果有机会提pr，顺手改一下。
 * <P>问gpt，大概是之前里面可能是Supplier需要额外触发下，改的时候没注意
 */
public class UsingDemo {

    public static void main(String[] args) {
        Function<Resource, Mono<String>> inner = resource -> {
            System.out.println("inner.apply 收到资源：" + resource.name());
            return Mono.just("hello " + resource.name());
        };

        // 传函数对象，不会在这里调用 inner.apply。
        Mono<String> result = Mono.using(Resource::acquire, inner, Resource::release);
        result.block();

        Mono<String> result1 = Mono.using(
                Resource::acquire,
                resource -> {
                    System.out.println("   包装函数收到资源，转交给 inner.apply");
                    return inner.apply(resource);
                },
                Resource::release);
        result1.block();

        Flux<String> result2 = Flux.using(Resource::acquire, inner, Resource::release);
        result2.blockLast();

        Flux<String> result3 = Flux.using(
                Resource::acquire,
                resource -> {
                    System.out.println("   包装函数收到资源，转交给 inner.apply");
                    return inner.apply(resource);
                },
                Resource::release);
        result3.blockLast();
    }




    private record Resource(String name) {
        static Resource acquire() {
            System.out.println("获取资源");
            return new Resource("demo-resource");
        }

        void release() {
            System.out.println("释放资源");
        }
    }
}
