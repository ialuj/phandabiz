package com.phandabiz.phandabiz_api.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class PushDtos {

    public record Keys(
        @NotBlank String p256dh,
        @NotBlank String auth
    ) {}

    public record SubscribeRequest(
        @NotBlank String endpoint,
        @NotNull @Valid Keys keys
    ) {}

    public record UnsubscribeRequest(
        @NotBlank String endpoint
    ) {}

    public record VapidPublicKeyResponse(
        String publicKey
    ) {}
}
