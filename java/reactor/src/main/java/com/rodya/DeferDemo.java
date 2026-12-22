package com.rodya;

import org.junit.jupiter.api.Test;
import org.reactivestreams.Subscription;
import reactor.core.publisher.BaseSubscriber;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/**
 * flatMap的语义是，onNext到时，触发 Function，返回一个发布者，然后下游subscribe这个发布者。
 * <P> 基础的reactor可以想象成一个链，而flatMap可以看成在该节点new出一个新链，并让下游订阅这个链。且不中断和上游关系。
 * 且 flatMap 内部逻辑可能会返回各种不同的链，其实整个视图可以看成一个图。就是类似的能力让reactor链能拓展成图，再加上函数封装，
 * return等让代码变得难以review
 * <P> defer的语义，是当subscribe到该节点的时候，触发里面的lambda new出链并订阅，defer必须是个源头。可以综合then等方法打出
 * 组合拳，then的效果是到该节点时触发的是onComplete,则触发里面的链，并让下游订阅。但是then是不正常传递onNext。
 */
public class DeferDemo {

    @Test
    public void defer() {
        Mono.defer(() -> {
            System.out.println("打开第一层");

            return Mono.defer(() -> {
                System.out.println("打开第二层");

                return Mono.defer(() -> {
                    System.out.println("打开第三层");
                    return Mono.just("hello");
                });
            });
        }).block();
        BaseSubscriber<String> subscriber = new BaseSubscriber<>() {
            @Override
            protected void hookOnSubscribe(Subscription subscription) {
            }

            @Override
            protected void hookOnNext(String value) {
                System.out.println("收到 onNext: " + value);
            }
        };
        // 源码 subscribe时触发 supplier.get，也就是返回Mono.just，也就是subscribe时动态订阅。
        Mono.defer(() -> {
            System.out.println("执行 defer 的 Supplier");
            return Mono.just("hello");
        }).subscribe(subscriber);
        subscriber.request(1);
    }

    @Test
    public void thenDefer() {
        Sinks.Empty<Void> a = Sinks.empty();

        Mono<String> chain = a.asMono()
                .then(Mono.defer(() -> {
                    System.out.println("defer 被订阅，执行 Supplier");
                    return Mono.just("B 的结果");
                }));


        BaseSubscriber<String> subscriber = new BaseSubscriber<>() {
            @Override
            protected void hookOnSubscribe(Subscription subscription) {
            }

            @Override
            protected void hookOnNext(String value) {
                System.out.println("下游收到 onNext: " + value);
            }
        };

        chain.subscribe(subscriber);
        a.tryEmitEmpty();
        subscriber.request(1);
    }
}
