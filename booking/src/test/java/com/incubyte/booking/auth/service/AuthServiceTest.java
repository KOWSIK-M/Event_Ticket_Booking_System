package com.incubyte.booking.auth.service;

import com.incubyte.booking.auth.dto.LoginRequest;
import com.incubyte.booking.auth.dto.RegisterRequest;
import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder passwords;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwt;
    @InjectMocks AuthService service;

    @Test
    void registerNormalizesEmailHashesPasswordAndCreatesOnlyUserRole() {
        when(users.existsByEmailIgnoreCase("sam@example.com")).thenReturn(false);
        when(passwords.encode("password123")).thenReturn("bcrypt-hash");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwt.generate("sam@example.com", "USER")).thenReturn("signed-token");

        var response = service.register(new RegisterRequest("  Sam@Example.com ", "password123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertEquals("sam@example.com", saved.getValue().getEmail());
        assertEquals("bcrypt-hash", saved.getValue().getPasswordHash());
        assertEquals("USER", saved.getValue().getRole());
        assertEquals("Bearer", response.tokenType());
        assertEquals("signed-token", response.accessToken());
        assertEquals("USER", response.role());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("sam@example.com")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.register(new RegisterRequest("Sam@example.com", "password123")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(users, never()).save(any());
    }

    @Test
    void loginAuthenticatesAndReturnsTokenUsingStoredRole() {
        when(users.findByEmailIgnoreCase("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "hash")));
        when(jwt.generate("admin@example.com", "USER")).thenReturn("signed-token");

        var response = service.login(new LoginRequest(" ADMIN@example.com ", "correct-password"));

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        assertEquals("signed-token", response.accessToken());
        assertEquals("admin@example.com", response.email());
        assertEquals("USER", response.role());
    }
}
