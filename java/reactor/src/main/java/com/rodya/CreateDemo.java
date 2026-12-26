package com.rodya;

import net.bytebuddy.build.Plugin;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 本质就是将让我们有机会拿到上游的入参，从而更灵活的组织代码。agentscope就是，入口将sink存到content里，产生数据后再掉触发下游链。
 */
public class CreateDemo {
    @Test
    public void createDemo() {
        List<Function<String, FluxSink<String>>> sinkContext = new ArrayList<>();

        Flux<String> flux = Flux.create(sink -> {
            sink.next("hello");
            sinkContext.add(sink::next);
        });

        flux.subscribe(System.out::println);
        Function<String, FluxSink<String>> sink = sinkContext.get(0);
        sink.apply("world!");
    }

}
