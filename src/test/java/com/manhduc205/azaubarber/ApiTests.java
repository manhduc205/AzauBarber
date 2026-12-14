package com.manhduc205.azaubarber;

import com.manhduc205.azaubarber.configs.ClientAddress;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiTests {
    @Autowired MockMvc mvc;

    @Test
    void trustOnlyTheHeaderOfTheConnectedProxy() {
        var addresses = new ClientAddress("172.29.115.10");
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");
        var real = addresses.hash(request);
        request.addHeader("CF-Connecting-IP", "192.0.2.1");
        request.addHeader("X-Real-IP", "192.0.2.2");
        request.setRemoteAddr("172.29.115.10");
        var proxied = addresses.hash(request);
        request.setRemoteAddr("192.0.2.2");
        assertThat(addresses.hash(request)).isEqualTo(proxied).isNotEqualTo(real);
        request.setRemoteAddr("192.0.2.3");
        assertThat(addresses.hash(request)).isNotIn(real, proxied);
    }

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
