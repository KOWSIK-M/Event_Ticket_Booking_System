package com.incubyte.booking.auth.service;

import com.incubyte.booking.auth.dto.*;
import com.incubyte.booking.auth.entity.User;
import com.incubyte.booking.auth.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  private final UserRepository users;
  private final PasswordEncoder passwords;
  private final AuthenticationManager authenticationManager;
  private final JwtService jwt;

  public AuthService(
      UserRepository users,
      PasswordEncoder passwords,
      AuthenticationManager authenticationManager,
      JwtService jwt) {
    this.users = users;
    this.passwords = passwords;
    this.authenticationManager = authenticationManager;
    this.jwt = jwt;
  }

  public AuthResponse register(RegisterRequest request) {
    String email = request.email().trim().toLowerCase();
    if (users.existsByEmailIgnoreCase(email))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
    User user = users.save(new User(email, passwords.encode(request.password())));
    return new AuthResponse(
        "Bearer", jwt.generate(user.getEmail(), user.getRole()), user.getEmail(), user.getRole());
  }

  public AuthResponse login(LoginRequest request) {
    String email = request.email().trim().toLowerCase();
    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(email, request.password()));
    User user = users.findByEmailIgnoreCase(email).orElseThrow();
    return new AuthResponse("Bearer", jwt.generate(email, user.getRole()), email, user.getRole());
  }

  public AccountResponse currentAccount(String email) {
    User user =
        users
            .findByEmailIgnoreCase(email)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    return new AccountResponse(user.getEmail(), user.getRole());
  }
}
