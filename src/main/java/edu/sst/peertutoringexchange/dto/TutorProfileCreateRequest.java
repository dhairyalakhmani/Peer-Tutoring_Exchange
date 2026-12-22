package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record TutorProfileCreateRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank String bio,
        @NotEmpty Set<@NotBlank String> tags
) {
}
