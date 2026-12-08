package com.rodya.dubbo.ser2ref;

import com.rodya.dubbo.ser2ref.dao.Hello;
import com.rodya.dubbo.ser2ref.dao.HelloImpl;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ProtocolConfig;
import org.apache.dubbo.config.ServiceConfig;

import java.io.IOException;

public class ProviderApp {
    public static void main(String[] args) throws IOException {

        ServiceConfig<Hello> serviceConfig =
                new ServiceConfig<>();

        serviceConfig.setApplication(new ApplicationConfig("demo-provider"));
        serviceConfig.setInterface(Hello.class);
        serviceConfig.setRef(new HelloImpl());
        serviceConfig.setProtocol(new ProtocolConfig("dubbo", 20880));

        serviceConfig.setGroup("demo");
        serviceConfig.setVersion("1.0.0");
        serviceConfig.setTimeout(3000);

// 发布服务
        serviceConfig.export();
        System.in.read();
    }
}
