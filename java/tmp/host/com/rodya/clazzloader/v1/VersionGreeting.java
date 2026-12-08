package com.rodya.clazzloader.v1;

import com.rodya.spi.Greeting;

public class VersionGreeting implements Greeting {

    private static int counter = 0;
    private final String tag = "host";

    @Override
    public String name() {
        return "plugin-" + tag;
    }

    @Override
    public String greet() {
        return tag + "-hello #" + (++counter);
    }
}