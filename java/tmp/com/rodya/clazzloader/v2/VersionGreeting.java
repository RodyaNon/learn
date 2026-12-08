package com.rodya.clazzloader.v2;

import com.rodya.spi.Greeting;

public class VersionGreeting implements Greeting {

    // 静态字段
    private static int counter = 0;

    private final String tag = "v2";

    @Override
        public String name() {
            return "plugin-" + tag;
    }

    @Override
    public String greet() {
        return tag + "-hello #" + (++counter);
    }
}
