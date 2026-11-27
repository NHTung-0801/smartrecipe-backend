package com.smartrecipe.smartrecipe_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerRedisTest {
    @Test
    void redisConnectionFailureReturnsTemporaryErrorWithoutConnectionDetails() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new RedisFailureController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(get("/test/redis"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("REDIS_UNAVAILABLE"))
                .andExpect(jsonPath("$.message", not(containsString("private-host"))));
    }

    @Test
    void redisCommandFailureAlsoReturnsTemporaryError() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new RedisFailureController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(get("/test/redis-command"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("REDIS_UNAVAILABLE"))
                .andExpect(jsonPath("$.message", not(containsString("private-host"))));
    }

    @RestController
    static class RedisFailureController {
        @GetMapping("/test/redis")
        void fail() {
            throw new RedisConnectionFailureException("private-host:6379 unavailable");
        }

        @GetMapping("/test/redis-command")
        void commandFailure() {
            throw new RedisSystemException("private-host:6379 command timeout", new RuntimeException("timeout"));
        }
    }
}
