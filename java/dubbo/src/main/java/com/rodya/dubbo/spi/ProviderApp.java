package com.rodya.dubbo.spi;

import com.rodya.dubbo.Greeter;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ProtocolConfig;
import org.apache.dubbo.config.ServiceConfig;
import org.apache.dubbo.config.bootstrap.DubboBootstrap;

public class ProviderApp {
    public static void main(String[] args) {
        ServiceConfig<Greeter> service = new ServiceConfig<>();

        service.setInterface(Greeter.class);

        service.setRef(new TriGreeterImpl());
        ApplicationConfig application =
                new ApplicationConfig("idl-spi-provider");

        application.setQosEnable(false);

        DubboBootstrap.getInstance()
                .application(application)
                .protocol(
                        new ProtocolConfig(
                                CommonConstants.TRIPLE,
                                50052
                        )
                )
                .service(service)
                .start()
                .await();
    }
}
