package com.caipiao.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("彩预测 - 彩票数据分析与预测系统 API")
                        .version("1.0.0")
                        .description("提供双色球/大乐透开奖数据同步、号码预测、中奖查询、历史匹配与大模型融合分析接口")
                        .contact(new Contact().name("Caipiao Dev Team"))
                        .license(new License().name("Apache 2.0")));
    }
}
