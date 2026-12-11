# 让古法review再次伟大 🫡忠诚！

## tiny_spring
1. ioc
2. aop(仅解析类和方法)
3. 循环依赖（我已参透符文🫪）
4. mvc

## 封装easyEasy
1. 上传：使用 @UploadExcel 和 @ExcelData 注解，使得上传 Excel文件 自动解析到List注入参数。
2. 下载：使用 @GetExcel 返回List<T> 自动装配 Excel文件
3. 大文件上传：@UploadExcel 带参数，进行自动分批上传。遵循尽量完成准则，返回错误参数，返回插入失败批次。（大文件还是做异步任务，纯练手）