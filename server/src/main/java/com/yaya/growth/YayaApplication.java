package com.yaya.growth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan({
        "com.yaya.growth.user.mapper",
        "com.yaya.growth.baby.mapper",
        "com.yaya.growth.growth.mapper",
        "com.yaya.growth.food.mapper",
        "com.yaya.growth.product.mapper",
        "com.yaya.growth.rebate.mapper",
        "com.yaya.growth.member.mapper",
        "com.yaya.growth.audit.mapper",
        "com.yaya.growth.admin.mapper"
})
public class YayaApplication {

    public static void main(String[] args) {
        SpringApplication.run(YayaApplication.class, args);
    }
}
