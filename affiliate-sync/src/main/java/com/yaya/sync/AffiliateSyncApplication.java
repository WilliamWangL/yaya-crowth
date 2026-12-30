package com.yaya.sync;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 联盟订单拉取与归因服务：
 * 定时从京东联盟 / 多多进宝拉取订单增量，按 subUnionId / custom_parameters
 * 匹配 affiliate_click 自动归因，并联动返利与钱包（与主服务管理端口径一致）。
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.yaya.sync.mapper")
public class AffiliateSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(AffiliateSyncApplication.class, args);
    }
}