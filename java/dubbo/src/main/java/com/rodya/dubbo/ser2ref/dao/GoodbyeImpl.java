package com.rodya.dubbo.ser2ref.dao;

public class GoodbyeImpl implements Goodbye {
    @Override
    public String goodBye(String name) {
        return "Goodbye " + name;
    }
}
