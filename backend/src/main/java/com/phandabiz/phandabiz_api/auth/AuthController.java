package com.phandabiz.phandabiz_api.auth;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.phandabiz.phandabiz_api.user.Role;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	@Autowired
	private AuthService authService;

	public record RegisterRequest(@NotBlank(message = "Telefone é obrigatório") String phone,
			@Email(message = "Email inválido") String email,
			@NotBlank @Size(min = 6, message = "A palavra-passe deve ter pelo menos 6 caracteres") String password,
			@NotBlank(message = "Nome é obrigatório") String displayName) {
	}

	public record LoginRequest(@NotBlank String phone, @NotBlank String password) {
	}

	public record AuthResponse(String token, UUID userId, String displayName, Role role) {
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
		return authService.register(req);
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest req) {
		return authService.login(req);
	}
}
