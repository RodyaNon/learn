package com.rodya.spring.web;

import java.util.HashMap;
import java.util.Map;

// 前后端一起的年代
// 诸如此类，可以在这里做word，excel模板之类的。
public class ModelAndView {
    private String view;

    private Map<String, String> context = new HashMap<>();

    public String getView() {
        return view;
    }

    public void setView(String view) {
        this.view = view;
    }

    public Map<String, String> getContext() {
        return context;
    }

    public void setContext(Map<String, String> context) {
        this.context = context;
    }
}
