package com.splitsmart.dto;

import jakarta.validation.constraints.NotBlank;

public record GroupRequest(
        @NotBlank(message = "name is required") String name,
        String description
) {
}
