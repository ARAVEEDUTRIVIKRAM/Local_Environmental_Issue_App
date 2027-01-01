package com.environment.controller;
import com.environment.dto.AuthRequest;
import com.environment.dto.AuthResponse;
import com.environment.model.User;
import com.environment.model.Role;
import com.environment.repository.UserRepository;
import com.environment.security.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid AuthRequest req) {
        var auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
        User user = userRepo.findByUsername(auth.getName()).orElseThrow();
        return ResponseEntity.ok(new AuthResponse(jwtUtil.generateToken(user.getUsername()), user.getRole().name(), user.getFullName()));
    }
    @PostMapping("/register")
    public ResponseEntity<Map<String,String>> register(@RequestBody @Valid AuthRequest req) {
        String username = req.getUsername().trim();
        if (!username.matches("[A-Za-z0-9._-]{3,60}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be 3–60 letters, numbers, dots, hyphens or underscores");
        String password = req.getPassword();
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use at least 12 characters and no more than 72 UTF-8 bytes");
        if (userRepo.findByUsername(username).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        try {
            userRepo.saveAndFlush(User.builder().username(username).password(encoder.encode(password))
                .role(Role.CITIZEN).fullName(username).email("").build());
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Citizen account created"));
    }
}
