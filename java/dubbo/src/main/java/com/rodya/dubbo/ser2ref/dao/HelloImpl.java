package com.rodya.dubbo.ser2ref.dao;

public class HelloImpl implements Hello {
    @Override
    public String sayHello(String name) {
        return "hello " + name;
    }
}
