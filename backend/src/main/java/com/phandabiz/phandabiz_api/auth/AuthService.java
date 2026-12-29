package com.phandabiz.phandabiz_api.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.user.Role;
import com.phandabiz.phandabiz_api.user.User;
import com.phandabiz.phandabiz_api.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private PasswordEncoder passwordEncoder;
	
	@Autowired
	private JwtService jwtService;

	@Transactional
	public AuthController.AuthResponse register(AuthController.RegisterRequest req) {
		if (userRepository.existsByPhone(req.phone())) {
			throw new IllegalArgumentException("Número de telefone já registado.");
		}

		User user = userRepository.save(User.builder().phone(req.phone().trim())
				.email(req.email() != null && !req.email().isBlank() ? req.email().trim() : null)
				.passwordHash(passwordEncoder.encode(req.password())).displayName(req.displayName().trim())
				.role(Role.USER).build());

		return new AuthController.AuthResponse(jwtService.generateToken(user), user.getId(), user.getDisplayName(),
				user.getRole());
	}

	public AuthController.AuthResponse login(AuthController.LoginRequest req) {
		User user = userRepository.findByPhone(req.phone().trim())
				.orElseThrow(() -> new IllegalArgumentException("Telefone ou palavra-passe inválidos."));

		if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
			throw new IllegalArgumentException("Telefone ou palavra-passe inválidos.");
		}

		return new AuthController.AuthResponse(jwtService.generateToken(user), user.getId(), user.getDisplayName(),
				user.getRole());
	}
}
