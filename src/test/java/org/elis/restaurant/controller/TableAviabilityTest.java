package org.elis.restaurant.controller;

import org.elis.restaurant.RestaurantBookingApplication;
import org.elis.restaurant.entity.TimeSlot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.LocalDate;

@SpringBootTest
@ContextConfiguration(classes = RestaurantBookingApplication.class)
//SE NON DOBBIAMO TESTARE LA SECURITY
@AutoConfigureMockMvc
public class TableAviabilityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    protected void testAviability() throws Exception {
        LocalDate data= LocalDate.of(2026,12,18);
        TimeSlot timeSlot= TimeSlot.LUNCH;
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders
                .get("/api/tables/availability?date="+data+"&timeSlot="+timeSlot);
        ResultMatcher r1= MockMvcResultMatchers.status().isOk();
        ResultMatcher r2= MockMvcResultMatchers.content().contentType("application/json");
        ResultMatcher r3= MockMvcResultMatchers.jsonPath("$.available").isBoolean();
        ResultMatcher r4= MockMvcResultMatchers.jsonPath("$.freeTables[0].tableNumber").isNumber();
        mockMvc.perform(request).andExpect(r1).andExpect(r2).andExpect(r3).andExpect(r4);
    }
}
