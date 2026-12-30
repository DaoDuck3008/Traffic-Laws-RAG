package com.example.tlrag;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
abstract class AbstractProductApiTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void create_read_update_and_conflicts() throws Exception {
        String sku = "SKU-" + UUID.randomUUID();
        String location = mvc.perform(post("/api/v1/products").with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"%s","name":"Keyboard","price":10.50}""".formatted(sku)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(0))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"));

        String update = """
                {"name":"Mouse","price":5,"version":0}""";
        mvc.perform(put(location).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(put(location).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_VERSION_CONFLICT"));

        mvc.perform(post("/api/v1/products").with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"%s","name":"Other","price":1}""".formatted(sku)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_SKU_EXISTS"));

        mvc.perform(get("/api/v1/products").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(greaterThanOrEqualTo(1)));
    }

    @Test
    void error_responses() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mvc.perform(post("/api/v1/products").with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/products?size=1000").with(jwt()))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/products/00000000-0000-0000-0000-000000000000").with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }
}
