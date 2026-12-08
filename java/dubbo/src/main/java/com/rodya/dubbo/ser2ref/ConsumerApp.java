package com.rodya.dubbo.ser2ref;

import com.rodya.dubbo.ser2ref.dao.Hello;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ReferenceConfig;

import java.io.IOException;

public class ConsumerApp {
    public static void main(String[] args) throws IOException {
        ApplicationConfig application =
                new ApplicationConfig("demo-consumer");
        application.setQosEnable(false);

        ReferenceConfig<Hello> referenceConfig =
                new ReferenceConfig<>();

        referenceConfig.setApplication(application);
        referenceConfig.setInterface(Hello.class);
        referenceConfig.setUrl(
                "dubbo://127.0.0.1:20880/" + Hello.class.getName()
        );

        referenceConfig.setGroup("demo");
        referenceConfig.setVersion("1.0.0");
        referenceConfig.setTimeout(3000);

        // 创建并获取代理对象
        Hello helloer = referenceConfig.get();

        // 通过代理发起远程调用
        String result = helloer.sayHello("joker");
        System.out.println(result);
    }
}
