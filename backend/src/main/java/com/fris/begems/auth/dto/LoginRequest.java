package com.fris.begems.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

/**
 * {@code organizationId} disambiguates which account to sign in to when the same email
 * owns an account in more than one organization; leave it null on the first attempt.
 */
public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, UUID organizationId) {
}
