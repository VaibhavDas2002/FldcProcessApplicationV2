package com.nic.fldcprocessapplicationv2.controller;

import java.util.concurrent.CompletableFuture;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nic.fldcprocessapplicationv2.dto.response.ApiResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/test")
public class TestController {

    @GetMapping("/testapi")
    @Async("taskExecutor")
    public CompletableFuture<ApiResponse<String>> test() {
        log.info("testapi HIT");
        return CompletableFuture.completedFuture(
                ApiResponse.success(HttpStatus.OK, "testapi", "Test API"));
    }

}
