package com.rodya.dubbo.spi;

import com.rodya.dubbo.Greeter;
import com.rodya.dubbo.GreeterReply;
import com.rodya.dubbo.GreeterRequest;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ReferenceConfig;
import org.apache.dubbo.config.bootstrap.DubboBootstrap;
import org.apache.dubbo.rpc.RpcContext;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class ConsumerApp {

    public static void main(String[] args) throws InterruptedException, ExecutionException, TimeoutException {
        DubboBootstrap bootstrap = DubboBootstrap.getInstance();

        ApplicationConfig application =
                new ApplicationConfig("idl-spi-consumer");

        application.setQosEnable(false);

        bootstrap.application(application);
        ReferenceConfig<Greeter> reference = new ReferenceConfig<>();
        reference.setInterface(Greeter.class);
        reference.setUrl("tri://127.0.0.1:50052");

        bootstrap.reference(reference).start();

        Greeter greeter = reference.get();

        RpcContext.getClientAttachment()
                .setAttachment("traceId","sync-001");

        GreeterReply res = greeter.greet(
                GreeterRequest.newBuilder()
                        .setName("Tom")
                        .build()
        );

        System.out.println(
                "[Consumer] :" + res.getMessage()
        );

        RpcContext.getClientAttachment().clearAttachments();

        bootstrap.stop();

    }
}
