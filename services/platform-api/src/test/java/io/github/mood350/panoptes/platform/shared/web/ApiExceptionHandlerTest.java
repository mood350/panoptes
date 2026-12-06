package io.github.mood350.panoptes.platform.shared.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTest {

    record Leg(@Positive long amount) {}

    record Payload(@NotBlank String reference, @NotEmpty List<@Valid Leg> legs) {}

    @RestController
    static class TestController {
        @PostMapping("/test")
        String accept(@Valid @RequestBody Payload payload) {
            return "ok";
        }

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("secret-db-host:5432 password=xyz");
        }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new ApiExceptionHandler())
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void validationErrorsAre422WithJsonPointers() throws Exception {
        mvc.perform(post("/test").contentType(MediaType.APPLICATION_JSON)
                        .header(CorrelationIdFilter.HEADER, "corr-test-1")
                        .content("{\"reference\":\"\",\"legs\":[{\"amount\":-5}]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.type").value("https://docs.panoptes.example/errors/validation-failed"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.correlation_id").value("corr-test-1"))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[?(@.pointer == '/legs/0/amount')].code").value("POSITIVE"))
                .andExpect(jsonPath("$.errors[?(@.pointer == '/reference')].code").value("NOTBLANK"));
    }

    @Test
    void malformedJsonIs400() throws Exception {
        mvc.perform(post("/test").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.correlation_id", startsWith("corr-")));
    }

    @Test
    void unexpectedErrorIs500WithoutLeakingDetails() throws Exception {
        mvc.perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret-db-host"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void wrongMediaTypeIs415() throws Exception {
        mvc.perform(post("/test").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void wrongMethodIs405WithItsOwnCode() throws Exception {
        mvc.perform(get("/test"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.type").value("https://docs.panoptes.example/errors/method-not-allowed"));
    }

    @Test
    void correlationIdIsEchoedOrReplacedWhenInvalid() throws Exception {
        mvc.perform(get("/boom").header(CorrelationIdFilter.HEADER, "ok-id_42"))
                .andExpect(header().string(CorrelationIdFilter.HEADER, "ok-id_42"));
        mvc.perform(get("/boom").header(CorrelationIdFilter.HEADER, "bad\r\ninjected"))
                .andExpect(header().string(CorrelationIdFilter.HEADER, startsWith("corr-")))
                .andExpect(jsonPath("$.correlation_id", startsWith("corr-")));
    }
}
