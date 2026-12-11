package com.rodya.easyexcel;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 写过tiny spring的都知道，HandlerAdapter这里本质是一个先到先得的处理器链表。
 * <P> 如果json处理器一看到ResponseBody，则当成json处理了。所以我们得吧excel处理器提前。
 */
@Configuration
public class DawnLoadExcelHandlerConfiguration {

    @Autowired
    private RequestMappingHandlerAdapter adapter;

    @PostConstruct
    public void insertExcelHandler() {
        List<HandlerMethodReturnValueHandler> newList =
                new ArrayList<>(Objects.requireNonNull(adapter.getReturnValueHandlers()));
        newList.add(0, new DownLoadExcelReturnValueHandler());
        adapter.setReturnValueHandlers(newList);
    }
}
