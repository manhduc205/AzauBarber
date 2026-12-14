package com.manhduc205.azaubarber;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiTests {
    @Autowired MockMvc mvc;

    @Test
    void publicSite() throws Exception {
        mvc.perform(get("/api/v1/shop")).andExpect(status().isOk()).andExpect(jsonPath("$.interval").value(20));
        mvc.perform(get("/api/v1/services")).andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].price").value(50000))
                .andExpect(jsonPath("$[0].childPrice").value(40000))
                .andExpect(jsonPath("$[1].maxPrice").value(450000));
        mvc.perform(get("/api/v1/admin/shop")).andExpect(status().isUnauthorized());
    }
}
