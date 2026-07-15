package com.eleme.user.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ynu.edu.entity.User;

@RefreshScope
@RestController
@RequestMapping("/user")
public class ProviderController {
    @Value("${demo.message:user-service}")
    private String message;

    @GetMapping("/getUserById/{userId}")
    public User getUserById(@PathVariable("userId") Integer userId) {
        return buildUser(userId, " from 14100");
    }

    @GetMapping("/failure/{userId}")
    public User failure(@PathVariable("userId") Integer userId) {
        throw new IllegalStateException("failure call for circuit breaker A");
    }

    @GetMapping("/slow/{userId}")
    public User slow(@PathVariable("userId") Integer userId) throws InterruptedException {
        Thread.sleep(2500);
        return buildUser(userId, " slow call from 14100");
    }

    @GetMapping("/bulkhead/{userId}")
    public User bulkhead(@PathVariable("userId") Integer userId) throws InterruptedException {
        Thread.sleep(1000);
        return buildUser(userId, " bulkhead call from 14100");
    }

    private User buildUser(Integer userId, String suffix) {
        User user = new User();
        user.setUserId(userId);
        user.setUserName(message + suffix);
        user.setUserPassword("123456");
        return user;
    }
}
