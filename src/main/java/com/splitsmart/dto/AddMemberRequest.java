package com.splitsmart.dto;

import jakarta.validation.constraints.NotBlank;

public record AddMemberRequest(
        @NotBlank(message = "email is required") String email
) {
}
