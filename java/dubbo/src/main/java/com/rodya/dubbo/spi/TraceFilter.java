package com.rodya.dubbo.spi;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

@Activate(
        group = {
                CommonConstants.PROVIDER,
                CommonConstants.CONSUMER
        },
        order = 100
)
public class TraceFilter implements Filter {

    @Override
    public Result invoke(
            Invoker<?> invoker,
            Invocation invocation
    ) throws RpcException {
        String side = invoker.getUrl().getParameter(CommonConstants.SIDE_KEY,"unknow");

        String traceId = invocation.getAttachment("traceId");

        System.out.println("[TraceFilter]"
                + "[side=" + side + "]"
                + "[traceId=" + traceId + "] "
                + invoker.getInterface().getName()
                + "#"
                + invocation.getMethodName());
        return invoker.invoke(invocation);
    }
}
