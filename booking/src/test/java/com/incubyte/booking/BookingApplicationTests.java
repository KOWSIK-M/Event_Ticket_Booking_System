package com.incubyte.booking;

import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.auth.repository.UserRepository;
import com.incubyte.booking.bookings.entity.Booking;
import com.incubyte.booking.bookings.repository.BookingRepository;
import com.incubyte.booking.events.entity.Event;
import com.incubyte.booking.events.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingApplicationTests {
    @Autowired UserRepository users;
    @Autowired EventRepository events;
    @Autowired BookingRepository bookings;
    @Autowired MockMvc mockMvc;

    @Test
    void entityMappingsSupportUserEventAndBookingPersistence() {
        User user = users.save(new User("schema-check@example.com", "bcrypt-hash"));
        Event event = events.save(new Event("SCHEMA-01", "Schema Check", "Test Venue", "Music",
                LocalDateTime.now().plusDays(2), new BigDecimal("12.50"), 8));
        Booking booking = bookings.save(new Booking(user, event, 2, LocalDateTime.now()));

        assertEquals("schema-check@example.com", users.findById(user.getId()).orElseThrow().getEmail());
        assertEquals("SCHEMA-01", events.findById(event.getId()).orElseThrow().getEventCode());
        assertEquals(new BigDecimal("25.00"), bookings.findById(booking.getId()).orElseThrow().getTotalPrice());
    }

    @Test
    void registrationEndpointReturnsBearerToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"http-test@example.com","password":"password123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.email").value("http-test@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void registrationRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"bad-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registeredUserCanSignInWithFrontendAuthResponseFields() throws Exception {
        String credentials = """
                {"email":"signin-flow@example.com","password":"password123"}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.email").value("signin-flow@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void currentAccountEndpointResolvesRoleFromBearerToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"profile-test@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated());

        String token = com.jayway.jsonpath.JsonPath.read(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"profile-test@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("profile-test@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void eventListIsPublicForDiscovery() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk());
    }

    @Test
    void personalBookingsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUserCannotOpenAdminEventListings() throws Exception {
        mockMvc.perform(get("/api/events/manage"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanOpenAllEventListings() throws Exception {
        mockMvc.perform(get("/api/events/manage"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void regularUserCannotCreateEvent() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("FORBIDDEN-01")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateEvent() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("ADMIN-01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventCode").value("ADMIN-01"))
                .andExpect(jsonPath("$.availableSeats").value(4));
    }

    private String eventJson(String eventCode) {
        return """
                {"eventCode":"%s","name":"API Event","venue":"Test Hall","category":"Music","dateTime":"2099-01-01T19:00:00","ticketPrice":25.00,"availableSeats":4}
                """.formatted(eventCode);
    }
}
