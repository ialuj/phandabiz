package com.phandabiz.phandabiz_api.video;

import jakarta.validation.constraints.NotBlank;

public record UpdateVideoRequest(
    @NotBlank String title,
    String caption
) {}
