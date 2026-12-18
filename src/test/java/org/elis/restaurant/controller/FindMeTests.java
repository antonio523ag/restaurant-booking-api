package org.elis.restaurant.controller;

import org.elis.restaurant.RestaurantBookingApplication;
import org.elis.restaurant.dto.AuthResponse;
import org.elis.restaurant.dto.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ContextConfiguration(classes = RestaurantBookingApplication.class)
public class FindMeTests {

    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @BeforeEach
    protected void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    //@WithMockUser(roles = "ADMIN")
    @WithUserDetails("admin@restaurant.it")
    protected void testFindMe() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/reservations/my"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("mario.rossi@email.it")
    protected void testFindMeFunzionante() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/reservations/my"))
                .andExpect(status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].customerEmail").exists());


    }

    @Test
    protected void testFindMeFunzionanteSulSerio() throws Exception {
        LoginRequest l=new LoginRequest("giulia.bianchi@email.it","Customer123!");
        String json=mapper.writeValueAsString(l);
        MvcResult result =mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk()).andReturn();
        String response = result.getResponse().getContentAsString();
        AuthResponse authResponse = mapper.readValue(response, AuthResponse.class);
        String accessToken = authResponse.accessToken();
        mockMvc.perform(MockMvcRequestBuilders.get("/api/reservations/my").header("Authorization", "Bearer " + accessToken))

                .andExpect(status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].customerEmail").exists());


    }
}
