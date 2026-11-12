
package za.co.kgosix.learn.exception;

import jakarta.persistence.OptimisticLockException;

import org.junit.jupiter.api.Test;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerIntegrationTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @RestController
    static class TestController {

        @GetMapping("/test/optimistic-lock")
        public String optimisticLock() {
            throw new OptimisticLockingFailureException(
                    "Simulated concurrent update"
            );
        }

        @GetMapping("/test/jpa-optimistic-lock")
        public String jpaOptimisticLock() {
            throw new OptimisticLockException(
                    "Simulated JPA optimistic locking failure"
            );
        }

        @GetMapping("/test/not-found")
        public String notFound() {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Resource not found"
            );
        }
    }

    @Test
    void springOptimisticLockReturns409Conflict()
            throws Exception {

        mockMvc.perform(
                        get("/test/optimistic-lock")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(
                        "This record was updated by another request. "
                                + "Please refresh and try again."
                ))
                .andExpect(jsonPath("$.path")
                        .value("/test/optimistic-lock"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void jpaOptimisticLockReturns409Conflict()
            throws Exception {

        mockMvc.perform(
                        get("/test/jpa-optimistic-lock")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path")
                        .value("/test/jpa-optimistic-lock"));
    }

    @Test
    void unrelatedNotFoundExceptionStillReturns404()
            throws Exception {

        mockMvc.perform(
                        get("/test/not-found")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }
}
