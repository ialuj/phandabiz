package com.phandabiz.phandabiz_api.store;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.auth.JwtService;
import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.user.Role;
import com.phandabiz.phandabiz_api.user.User;
import com.phandabiz.phandabiz_api.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StoreService {

	@Autowired
    private StoreRepository storeRepository;
	
	@Autowired
    private UserRepository userRepository;
	
	@Autowired
    private JwtService jwtService;

    @Transactional
    public StoreController.StoreCreatedResponse createStore(UUID userId, StoreController.CreateStoreRequest req) {
        if (storeRepository.existsByOwnerId(userId)) {
            throw new IllegalArgumentException("Este utilizador já possui uma loja registada.");
        }

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilizador não encontrado."));

        Store store = storeRepository.save(Store.builder()
            .owner(user)
            .name(req.name().trim())
            .description(req.description())
            .category(req.category().trim())
            .whatsapp(req.whatsapp().trim())
            .location(req.location().trim())
            .verified(false)
            .build());

        user.setRole(Role.MERCHANT);
        userRepository.save(user);

        String newToken = jwtService.generateToken(user);
        return new StoreController.StoreCreatedResponse(store.getId(), store.getName(), newToken, user.getRole());
    }

    public StoreController.StorePublicDto getStore(UUID storeId) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));
        return new StoreController.StorePublicDto(
            store.getId(), store.getName(), store.getDescription(),
            store.getCategory(), store.getWhatsapp(), store.getLocation(), store.isVerified()
        );
    }
}

