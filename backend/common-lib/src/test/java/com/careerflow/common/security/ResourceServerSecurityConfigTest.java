package com.careerflow.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = ResourceServerSecurityConfigTest.TestApp.class,
        properties = {
                "careerflow.jwt.secret=change-me-change-me-change-me-change-me",
                "careerflow.internal-api-key=local-internal-key"
        }
)
@AutoConfigureMockMvc
class ResourceServerSecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthIsPublicAndApiRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/secure")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/secure").header(InternalApiKeyFilter.HEADER, "local-internal-key"))
                .andExpect(status().isOk());
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({ResourceServerSecurityConfig.class, InternalApiKeyFilter.class, SecureController.class})
    static class TestApp {
    }

    @RestController
    static class SecureController {
        @GetMapping("/api/v1/secure")
        String secure() {
            return "ok";
        }
    }
}
