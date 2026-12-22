package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

// PUT: the full editable state is required.
public record TutorProfileReplaceRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank String bio,
        @NotEmpty Set<@NotBlank String> tags
) {
}
