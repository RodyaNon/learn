package com.rodya.spring.sub;

import com.rodya.spring.Component;
import com.rodya.spring.web.*;

@Controller
@Component
@RequestMapping("/hello")
public class HelloController {

    @RequestMapping("/x")
    public String hello(@RequestParam("name") String name,@RequestParam("age") Integer age) {
        return String.format("<h1>hello world</h1> name: %s age: %s",name,age);
    }

    @Log
    @ResponseBody
    @RequestMapping("/json")
    public User json(@RequestParam("name") String name,@RequestParam("age") Integer age) {
        return new User(name,age);
    }
    @RequestMapping("/html")
    public ModelAndView html(@RequestParam("name") String name, @RequestParam("age") Integer age) {
        ModelAndView mv = new ModelAndView();
        mv.setView("index.html");
        mv.getContext().put("name",name);
        mv.getContext().put("age",age.toString());
        return mv;
    }
}
