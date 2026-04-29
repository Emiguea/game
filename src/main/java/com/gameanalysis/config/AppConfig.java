package com.gameanalysis.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@MapperScan("com.gameanalysis.mapper")
@EnableAsync
@EnableScheduling
public class AppConfig {
}
