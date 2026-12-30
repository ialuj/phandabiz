package com.phandabiz.phandabiz_api.notification;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private WebPushService webPushService;

    @GetMapping("/vapid-public-key")
    public ResponseEntity<PushDtos.VapidPublicKeyResponse> getVapidPublicKey() {
        return ResponseEntity.ok(
            new PushDtos.VapidPublicKeyResponse(webPushService.getPublicKey())
        );
    }

    @PostMapping("/subscribe")
    public ResponseEntity<Void> subscribe(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody PushDtos.SubscribeRequest req) {
        webPushService.subscribe(userId, req);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody PushDtos.UnsubscribeRequest req) {
        webPushService.unsubscribe(userId, req.endpoint());
        return ResponseEntity.noContent().build();
    }
}
