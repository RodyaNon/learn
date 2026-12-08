package com.rodya.spi;

public class CnGreeting implements Greeting {
    @Override
    public String name() {return "cn";}
    @Override
    public String greet(String name) {
        System.out.println("你好，世界！" + name);
        return "你好，世界！" + name;
    }
}
