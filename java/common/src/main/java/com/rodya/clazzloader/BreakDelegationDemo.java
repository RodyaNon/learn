package com.rodya.clazzloader;

import com.rodya.clazzloader.PluginFirst.PluginFirstClassLoader;
import com.rodya.spi.Greeting;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

public class BreakDelegationDemo {
    private static final Path OUT = Path.of("D:\\Projects\\intellij\\learn\\java\\tmp\\out");
    private static final String FQN = "com.rodya.clazzloader.v1.VersionGreeting";

    public static void main(String[] args) throws Exception {

        ClassLoader app = BreakDelegationDemo.class.getClassLoader();
        System.out.println("app : " + app);

        URL[] hostUrl   = { OUT.resolve("host").toUri().toURL() };
        URL[] pluginUrl = { OUT.resolve("v1").toUri().toURL() };

        try (URLClassLoader host = new URLClassLoader(hostUrl, app)) {

            Class<?> hostClass = host.loadClass(FQN);      // 宿主“旧版”先被定义
            System.out.println("宿主那份的 loader : " + hostClass.getClassLoader());

            System.out.println("\n--- 默认双亲委派 ---");
            try (URLClassLoader plain = new URLClassLoader(pluginUrl, host)) {
                Class<?> c = plain.loadClass(FQN);
                Greeting g = (Greeting) c.getDeclaredConstructor().newInstance();
                System.out.println("定义者 : " + c.getClassLoader());
                System.out.println("greet  : " + g.greet("rodya"));
            }

            System.out.println("\n--- 子优先 ---");
            try (PluginFirstClassLoader first =
                         new PluginFirstClassLoader(pluginUrl, host, "com.rodya.clazzloader.v1.")) {

                Class<?> c = first.loadClass(FQN);
                Greeting g = (Greeting) c.getDeclaredConstructor().newInstance();

                System.out.println("定义者 : " + c.getClassLoader());
                System.out.println("greet  : " + g.greet("rodya"));
                System.out.println("和宿主那份同一个 Class 吗 : " + (c == hostClass));
                System.out.println("接口定义者 : " + c.getInterfaces()[0].getClassLoader());

                System.out.println("\n--- 边界：这些仍然向上要 ---");
                System.out.println("java.lang.String 的 loader : " + first.loadClass("java.lang.String").getClassLoader());
                System.out.println("com.rodya.spi.Greeting 的 loader : " + first.loadClass("com.rodya.spi.Greeting").getClassLoader());
            }
        }
    }
}
