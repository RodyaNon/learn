package com.rodya.spring.sub;


import com.rodya.spring.Component;
import com.rodya.spring.web.Controller;
import com.rodya.spring.web.RequestMapping;
import com.rodya.spring.web.RequestParam;
import com.rodya.spring.web.ResponseBody;

@Component
@Controller
@ResponseBody
@RequestMapping("/json")
public class JsonController {
    @RequestMapping("/x")
    public String hello(@RequestParam("name") String name, @RequestParam("age") Integer age) {
        return String.format("<h1>hello world</h1> name: %s age: %s",name,age);
    }

    @ResponseBody
    @RequestMapping("/x1")
    public User json(@RequestParam("name") String name,@RequestParam("age") Integer age) {
        return new User(name,age);
    }

}
