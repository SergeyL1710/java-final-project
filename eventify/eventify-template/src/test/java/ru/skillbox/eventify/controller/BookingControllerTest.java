package ru.skillbox.eventify.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.skillbox.eventify.config.SecurityConfig;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.BookingService;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class BookingControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    BookingService bookingService;

    @MockitoBean
    UserRepository userRepository;

    private String token;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(10L);
        user.setEmail("user@example.com");
        user.setRole(UserRole.USER);
        token = jwtService.generateToken(user);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void createBookingReturns201() throws Exception {
        when(bookingService.createBooking(eq(10L), any()))
                .thenReturn(new BookingResponse(1L, null, "user@example.com",
                        2, null, null, false, "+03:00"));

        mockMvc.perform(post("/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketCount").value(2))
                .andExpect(jsonPath("$.confirmed").value(false));
    }

    @Test
    void myBookingsRequiresToken() throws Exception {
        when(bookingService.getUserBookings(10L)).thenReturn(List.of());

        mockMvc.perform(get("/bookings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bookings"))
                .andExpect(status().isForbidden());
    }
}

