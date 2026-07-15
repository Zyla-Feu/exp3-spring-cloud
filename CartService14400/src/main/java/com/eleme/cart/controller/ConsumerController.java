package com.eleme.cart.controller;

import com.eleme.cart.client.UserClient;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ynu.edu.entity.Cart;
import ynu.edu.entity.User;

@RefreshScope
@RestController
@RequestMapping("/cart")
public class ConsumerController {
    private final UserClient userClient;

    @Value("${demo.message:cart-service}")
    private String message;

    public ConsumerController(UserClient userClient) {
        this.userClient = userClient;
    }

    @GetMapping("/getCartById/{userId}")
    public Cart getCartById(@PathVariable("userId") Integer userId) {
        return buildCart(userClient.getUserById(userId), "openfeign");
    }

    @GetMapping("/circuitBreakerA/{userId}")
    @CircuitBreaker(name = "circuitBreakerA", fallbackMethod = "fallbackCircuitBreakerA")
    public Cart circuitBreakerA(@PathVariable("userId") Integer userId) {
        return buildCart(userClient.getUserForFailureCircuit(userId), "circuitBreakerA");
    }

    @GetMapping("/circuitBreakerB/{userId}")
    @CircuitBreaker(name = "circuitBreakerB", fallbackMethod = "fallbackCircuitBreakerB")
    public Cart circuitBreakerB(@PathVariable("userId") Integer userId) {
        return buildCart(userClient.getUserForSlowCircuit(userId), "circuitBreakerB");
    }

    @GetMapping("/bulkhead/{userId}")
    @Bulkhead(name = "bulkheadA", fallbackMethod = "fallbackBulkhead")
    public Cart bulkhead(@PathVariable("userId") Integer userId) {
        return buildCart(userClient.getUserForBulkhead(userId), "bulkheadA");
    }

    @GetMapping("/rateLimiter/{userId}")
    @RateLimiter(name = "rateLimiterA", fallbackMethod = "fallbackRateLimiter")
    public Cart rateLimiter(@PathVariable("userId") Integer userId) {
        return buildCart(userClient.getUserById(userId), "rateLimiterA");
    }

    public Cart fallbackCircuitBreakerA(Integer userId, Throwable throwable) {
        return fallbackCart(userId, "circuitBreakerA", throwable);
    }

    public Cart fallbackCircuitBreakerB(Integer userId, Throwable throwable) {
        return fallbackCart(userId, "circuitBreakerB", throwable);
    }

    public Cart fallbackBulkhead(Integer userId, Throwable throwable) {
        return fallbackCart(userId, "bulkheadA", throwable);
    }

    public Cart fallbackRateLimiter(Integer userId, Throwable throwable) {
        return fallbackCart(userId, "rateLimiterA", throwable);
    }

    private Cart buildCart(User user, String protectionName) {
        List<String> goodList = new ArrayList<>();
        goodList.add(message);
        goodList.add(protectionName);
        goodList.add("book");
        goodList.add("computer");

        Cart cart = new Cart();
        cart.setUser(user);
        cart.setGoodList(goodList);
        return cart;
    }

    private Cart fallbackCart(Integer userId, String protectionName, Throwable throwable) {
        User user = new User();
        user.setUserId(userId);
        user.setUserName("fallback from " + protectionName + ": " + throwable.getClass().getSimpleName());
        user.setUserPassword("fallback");
        return buildCart(user, protectionName + "-fallback");
    }
}
