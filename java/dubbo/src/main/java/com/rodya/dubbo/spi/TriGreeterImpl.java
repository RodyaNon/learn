package com.rodya.dubbo.spi;

import com.rodya.dubbo.DubboGreeterTriple;
import com.rodya.dubbo.GreeterReply;
import com.rodya.dubbo.GreeterRequest;
import org.apache.dubbo.rpc.RpcContext;

public class TriGreeterImpl extends DubboGreeterTriple.GreeterImplBase {

    @Override
    public GreeterReply greet(GreeterRequest request) {
        String traceId = RpcContext
                .getServerAttachment()
                .getAttachment("traceId");

        System.out.println(
                "[TriGreeterImpl] name="
                        + request.getName()
                        + "，traceId="
                        + traceId
        );

        return GreeterReply.newBuilder()
                .setMessage(
                        "Hello " + request.getName()
                                + "，traceId=" + traceId
                )
                .build();
    }
}
