package com.phandabiz.phandabiz_api.store;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.phandabiz.phandabiz_api.user.Role;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

	@Autowired
	private StoreService storeService;

	public record CreateStoreRequest(@NotBlank String name, String description, @NotBlank String category,
			@NotBlank String whatsapp, @NotBlank String location) {
	}

	public record StoreCreatedResponse(UUID storeId, String name, String newToken, Role role) {
	}

	public record StorePublicDto(UUID id, String name, String description, String category, String whatsapp,
			String location, boolean verified) {
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public StoreCreatedResponse createStore(@AuthenticationPrincipal UUID userId,
			@Valid @RequestBody CreateStoreRequest req) {
		return storeService.createStore(userId, req);
	}

	@GetMapping("/{id}")
	public StorePublicDto getStore(@PathVariable UUID id) {
		return storeService.getStore(id);
	}
}
