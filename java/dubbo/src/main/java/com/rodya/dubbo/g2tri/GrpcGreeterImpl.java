package com.rodya.dubbo.g2tri;

import com.rodya.dubbo.GreeterGrpc;
import com.rodya.dubbo.GreeterReply;
import com.rodya.dubbo.GreeterRequest;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GrpcGreeterImpl extends GreeterGrpc.GreeterImplBase {

    @Override
    public void greet(GreeterRequest request, StreamObserver<GreeterReply>  responseObserver) {
        try {
            final GreeterReply reply = GreeterReply.newBuilder()
                    .setMessage("👋 Hello! " + request.getName()+'.')
                    .build();
            responseObserver.onNext(reply);
            responseObserver.onCompleted();
        }catch (Throwable e){
            responseObserver.onError(e);
        }
    }
    @Override
    public StreamObserver<GreeterRequest> clientStream(StreamObserver<GreeterReply> responseObserver) {
        return new StreamObserver<GreeterRequest>() {
            private int count = 0;
            private final StringBuilder names = new StringBuilder();
            @Override
            public void onNext(GreeterRequest value) {
                count++;
                names.append(value.getName()).append("(").append(value.getI()).append(")");
                log.info("clientStream 收到第 {} 条",count);
            }

            @Override
            public void onError(Throwable throwable) {
                log.info("childStream 出错",throwable);
            }

            @Override
            public void onCompleted() {
                responseObserver.onNext(GreeterReply.newBuilder().
                        setMessage("共收到 "+ count + " 条：" +names)
                        .build());
                responseObserver.onCompleted();
            }
        };
    }


    @Override
    public void serverStream(GreeterRequest request, StreamObserver<GreeterReply> responseObserver) {
        log.info("receive request: {}", request.getName());
        for (int i = 0; i < 10; i++) {
            GreeterReply reply = GreeterReply.newBuilder().setMessage("reply from serverStream. " + i).build();
            responseObserver.onNext(reply);
        }
        responseObserver.onCompleted();
    }

    @Override
    public StreamObserver<GreeterRequest> biStream(StreamObserver<GreeterReply> responseObserver) {
        return new StreamObserver<GreeterRequest>() {
            @Override
            public void onNext(GreeterRequest value) {
                GreeterReply reply = GreeterReply.newBuilder().setMessage("reply from biStream "+value.getName()).build();
                responseObserver.onNext(reply);
            }

            @Override
            public void onError(Throwable throwable) {

            }

            @Override
            public void onCompleted() {

            }
        };
    }
}