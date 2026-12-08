package com.rodya.future;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.concurrent.*;
import static java.lang.Thread.sleep;

@Slf4j
public class CompletableFutureLearn {
    @Test
    // 核心就是Completion stack，这个类是一个采用头插法链表的lifo，维护cf之间的传递关系
    public void sample() {
        var f = new CompletableFuture<Integer>();
        // stack 持有dep，src，next
        // 这里f.stack，自己就是src,dep是f1。但是此时f1.stack = null,这是因为只要没有被当作cf使用过，也就不会有stack，因为压根没有上下游需求。下面的f2与f3建立关系使需要stack维护上下文关系才会出现。
        // 这里就是 f 初始化Completion类来维护自己和 f1的关系。
        var f1 = f.thenApply(v -> { System.out.println("A"); return v; });
        // 这里f.stack.next 变成了 一个新的 Completion类，映射着f2和f1的关系。如果看看源码很容易发现就是利用这个头插法链表lifo的消费下游多个消费者的。
        var f2 = f.thenApply(v -> { System.out.println("B"); return v; });
        // 这里可以打开f2.stack也不为空了，dep就是f3。因为本身f123都是cf都享用同一lifo逻辑
        var f3 = f2.thenApply(v -> { System.out.println("C"); return v; });
        var f4 = f2.thenApply(v -> { System.out.println("D"); return v; });
        // 也就是说，本质就是CF会维护一个栈来建立消费关系，每个节点知道自己从哪消费去哪放结果。同时每个栈节点还可以自己当栈头
        // 同时dep也可以单独建立栈 最后这串代码 最后建立的关系是 f: B->A, f2: D->C
        // 处理B的时候也就是f2，其不是直接在f2直接执行，而是先把f2的栈出栈压入f，也就是 C->D->A。最后结果也就是B C D A
        f.complete(1);
    }

    @Test
    public void bi() {
        try(ExecutorService pool = Executors.newFixedThreadPool(2)){
            CompletableFuture<String> hello = CompletableFuture.supplyAsync(() -> {
                try {
                    sleep(100);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                log.info("任务 1 完成");
                return "hello";
            },pool);
            CompletableFuture<String> world = CompletableFuture.supplyAsync(() -> {
                try {
                    sleep(10000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                log.info("任务 2 完成");
                return "world";
            }, pool);

            CompletableFuture<String> combined = hello.thenCombine(world, (h, w) -> {
                log.info("thenCombine 合并消息" + h + " " + w);
                return h + " " + w;
            });
            log.info("thenCombine 结果：" + combined.join());
        }

    }

    @Test
    public void either() {
        try(ExecutorService pool = Executors.newFixedThreadPool(2)){
            CompletableFuture<String> hcache = CompletableFuture.supplyAsync(() -> {
                try {
                    sleep(300);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                log.info("缓存返回：hello");
                return "cache hello world!";
            }, pool);

            CompletableFuture<String> wremote = CompletableFuture.supplyAsync(() -> {
                try {
                    sleep(1000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                log.info("远程返回");
                return "remote hello world!";
            }, pool);

            CompletableFuture<String> first = hcache.applyToEither(wremote, s -> {
                log.info("applyToEither 采用先到结果：" + s);
                return "最终：" + s;
            });
            log.info("哥们先走了");
            // log.info("applyToEither 结果：" + first.join());
        }
    }

    @Test
    public void exception() {
        ExecutorService pool = Executors.newFixedThreadPool(2);

        // whenComplete
        CompletableFuture<String> a = CompletableFuture.supplyAsync(
                () -> {throw new RuntimeException("数据库查询失败");}, pool);
        try {
            a.whenComplete((v, ex) ->
                    log.info("whenComplete " + ex.getMessage())).join();
        } catch (CompletionException e) {
            log.info(e.getMessage());
        }

        // handle 处理异常并设置兜底结果
        String b = CompletableFuture.<String>supplyAsync(() -> {throw new RuntimeException("数据库查询失败");}, pool)
                .handle((v, ex) -> {
                    if (ex != null) {
                        log.info("handle " + ex.getMessage());
                        return "兜底-订单默认值";
                    }
                    return v;
                }).join();
        log.info("handle " + b);

        // exceptionally 仅异常时兜底
        String c = CompletableFuture.<String>supplyAsync(() -> {throw new RuntimeException("数据库查询失败");}, pool)
                .exceptionally(ex -> {
                    log.info("exceptionally " + ex.getMessage());
                    return "兜底-缓存默认值";
                }).join();
        log.info("exceptionally " + c);
    }

}
