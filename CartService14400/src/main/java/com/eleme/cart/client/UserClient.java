package com.eleme.cart.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ynu.edu.entity.User;

@FeignClient(name = "user-service")
public interface UserClient {
    @GetMapping("/user/getUserById/{userId}")
    User getUserById(@PathVariable("userId") Integer userId);

    @GetMapping("/user/failure/{userId}")
    User getUserForFailureCircuit(@PathVariable("userId") Integer userId);

    @GetMapping("/user/slow/{userId}")
    User getUserForSlowCircuit(@PathVariable("userId") Integer userId);

    @GetMapping("/user/bulkhead/{userId}")
    User getUserForBulkhead(@PathVariable("userId") Integer userId);
}
