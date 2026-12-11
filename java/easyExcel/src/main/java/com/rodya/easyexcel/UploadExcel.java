package com.rodya.easyexcel;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UploadExcel {

    /**
     * =0：全量模式， 参数 Resolver，一次性注入完整 List；
     * <P> >0 ：分批模式，方法被 UploadExcelBatchAspect 驱动调用 N 次batchsize个
     */
    int batchSize() default 0;
}
