package com.example.metricsservice.controller;

import com.example.metricsservice.dto.AuthRequest;
import com.example.metricsservice.dto.AuthResponse;
import com.example.metricsservice.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Endpoint for obtaining JWT token")
public class AuthController {

    private final JwtService jwtService;

    @PostMapping("/auth")
    @Operation(summary = "Get JWT token", description = "Generates a JWT token for the given clientId. Any clientId is accepted.")
    @ApiResponse(responseCode = "200", description = "Token successfully generated")
    @ApiResponse(responseCode = "400", description = "Invalid request payload")
    public ResponseEntity<AuthResponse> authenticate(@Valid @RequestBody AuthRequest request) {
        String token = jwtService.generateToken(request.getClientId());
        return ResponseEntity.ok(new AuthResponse(token));
    }
}
