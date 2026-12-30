package com.caipiao;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
@MapperScan("com.caipiao.mapper")
public class CaipiaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(CaipiaoApplication.class, args);
    }
}
