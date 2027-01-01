package com.chris.kaldis.cinelog.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
class UiAsyncConfig {

    @Bean(destroyMethod = "shutdown")
    ExecutorService cinelogExecutor() {
        return Executors.newFixedThreadPool(4);
    }
}
