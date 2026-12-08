package com.rodya.clazzloader.PluginFirst;

import java.net.URL;
import java.net.URLClassLoader;

public class PluginFirstClassLoader extends URLClassLoader {

    private final String prefix;

    public PluginFirstClassLoader(URL[] urls,ClassLoader parent,String prefix) {
        super(urls,parent);
        this.prefix = prefix;
    }

    @Override
    public Class<?> loadClass(String name,boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {

            Class<?> c = findLoadedClass(name);
            if (c == null) {
                if (name.startsWith(prefix)) {  // 先找自己
                    try {
                        c = findClass(name);
                    } catch (ClassNotFoundException e) {
                        // 自己没有交给父类
                    }
                }
                if (c == null) {
                    c = getParent().loadClass(name);
                }
            }
            if (resolve) {
                resolveClass(c);
            }
            return c;
        }
    }
}
