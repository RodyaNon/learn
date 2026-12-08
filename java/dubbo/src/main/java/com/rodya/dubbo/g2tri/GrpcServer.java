package com.rodya.dubbo.g2tri;

import io.grpc.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.context.Lifecycle;

import java.io.IOException;
import java.util.Objects;

@Slf4j
public class GrpcServer implements Lifecycle {

    private final int port;
    private Server server;

    public GrpcServer(int port) {
        this.port = port;
    }

    public static void main(String[] args) throws IOException {
        GrpcServer server = new GrpcServer(50051);
        server.initialize();
        server.start();
        System.in.read();
    }

    @Override
    public void initialize() throws IllegalStateException {
        this.server = ServerBuilder.forPort(port)
                .addService(new GrpcGreeterImpl())
                .intercept(new EchoAttachmentInterceptor())
                .build();
    }

    @Override
    public void start() throws IllegalStateException {
        try {
            server.start();
            log.info("Grpc server started, listening on {}" , port);
        } catch (Throwable e) {
            throw new IllegalStateException("Start grpc server failed ",e);
        }
    }

    @Override
    public void destroy() throws IllegalStateException {
        server.shutdown();
    }

    private static class EchoAttachmentInterceptor implements ServerInterceptor {
        @Override
        public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                ServerCall<ReqT, RespT> serverCall,
                Metadata metadata, ServerCallHandler<ReqT, RespT> serverCallHandler) {
            ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT> forwardingCall = new ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT>(serverCall) {
                @Override
                public void close(Status status, Metadata trailers) {
                    final String key = "user-attachment";
                    final Metadata.Key<String> metaKey = Metadata.Key.of(key,
                            Metadata.ASCII_STRING_MARSHALLER);
                    if (metadata.containsKey(metaKey)) {
                        trailers.put(metaKey, "hello," + Objects.requireNonNull(
                                metadata.get(metaKey)));
                    }
                    super.close(status, trailers);
                }
            };
            return serverCallHandler.startCall(forwardingCall, metadata);
        }
    }
}
