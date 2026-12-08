package com.rodya.spi;

public class EnGreeting implements Greeting {
    @Override
    public String name() {return "en";}
    @Override
    public String greet(String rodya) {
        return "Hello World!";
    }
}
