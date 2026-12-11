package com.rodya.contorller;


import com.rodya.easyexcel.ExcelData;
import com.rodya.easyexcel.GetExcel;
import com.rodya.easyexcel.ImportResult;
import com.rodya.easyexcel.UploadExcel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/excel")
public class ExcelController {

    @GetMapping("/download")
    @GetExcel("用户数据$date")
    public List<User> download() {
        return data();
    }

    @PostMapping("/upload")
    @UploadExcel(batchSize = 50)
    public ImportResult upload(@ExcelData List<User> objects) {
        if (objects.get(0).age == 1 || objects.get(0).age == 101) {
            throw new RuntimeException();
        }
        System.out.println(objects.get(0));
        return null;
    }

    private List<User> data() {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            User user = new User();
            user.setAge(i);
            user.setName(UUID.randomUUID().toString());
            users.add(user);
        }
        return users;
    }
}
