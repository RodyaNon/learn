package com.rodya.dubbo.g2tri;

import com.rodya.dubbo.Greeter;
import com.rodya.dubbo.GreeterReply;
import com.rodya.dubbo.GreeterRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.stream.StreamObserver;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ReferenceConfig;
import org.apache.dubbo.config.bootstrap.DubboBootstrap;


import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Slf4j
public class TriOpClient {

    private static Greeter greeter;

    public static void main(String[] args) throws IOException, InterruptedException {

        DubboBootstrap bootstrap = DubboBootstrap.getInstance();
        ReferenceConfig<Greeter> ref = new ReferenceConfig<>();
        ref.setInterface(Greeter.class);
        ref.setProtocol(CommonConstants.TRIPLE);
        ref.setProxy(CommonConstants.NATIVE_STUB);
        ref.setTimeout(3000);
        ref.setUrl("tri://localhost:50051");

        bootstrap.application(new ApplicationConfig("tri-stub-consumer"))
                .reference(ref)
                .start();

        greeter = ref.get();

        // unary();
        clientStream();
    }
    public static void unary() {
        log.info("Start unary");
        final GreeterReply reply = greeter.greet(GreeterRequest.newBuilder()
                .setName("Rodya")
                .build());
        log.info("Unary reply <-{}", reply.getMessage());
    }

    private static void clientStream() throws InterruptedException {
        log.info("Start clientStream");

        CountDownLatch latch = new CountDownLatch(1);
        StreamObserver<GreeterRequest> requestStreamObserver = greeter.clientStream(new ClientStreamObserver(latch));

        for (int i = 0; i < 10; i++) {
            requestStreamObserver.onNext(GreeterRequest.newBuilder().setName("Rodya").setI(i).build());
        }
        requestStreamObserver.onCompleted();
        if (!latch.await(5, TimeUnit.SECONDS)) {
            log.warn("clientStream 5 秒内没收到回复，检查服务端 onCompleted 有没有 onNext");
        }
    }

    private static void serverStream() {
        GreeterRequest request = GreeterRequest.newBuilder().setName("server stream request.").build();
        greeter.serverStream(request, new SampleStreamObserver());
    }

    private static void biStream() {
        StreamObserver<GreeterRequest> requestStreamObserver = greeter.biStream(new SampleStreamObserver());
        for (int i = 0; i < 10; i++) {
            GreeterRequest request = GreeterRequest.newBuilder().setName("name-" + i).build();
            requestStreamObserver.onNext(request);
        }
        requestStreamObserver.onCompleted();
    }

    private static class SampleStreamObserver implements StreamObserver<GreeterReply> {

        @Override
        public void onNext(GreeterReply data) {
            log.info("stream <- reply:{}", data);
        }

        @Override
        public void onError(Throwable throwable) {
            log.error("stream onError", throwable);
            throwable.printStackTrace();
        }

        @Override
        public void onCompleted() {
            log.info("stream completed");
        }
    }

    private static class ClientStreamObserver implements StreamObserver<GreeterReply> {
        private final CountDownLatch latch;
        ClientStreamObserver(CountDownLatch latch) { this.latch = latch; }

        @Override
        public void onNext(GreeterReply data) {
            log.info("clientStream <- {}", data.getMessage());   // 用 getMessage，emoji 才正常
        }

        @Override
        public void onError(Throwable t) {
            log.error("clientStream 出错", t);
            latch.countDown();
        }

        @Override
        public void onCompleted() {
            log.info("clientStream completed");
            latch.countDown();
        }
    }
}
