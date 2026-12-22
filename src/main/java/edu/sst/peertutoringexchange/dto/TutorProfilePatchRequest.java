package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

// PATCH: every field is optional. A missing field or an explicit null means "leave unchanged".
// A supplied field must still be valid (no blank text, no empty tag set).
public record TutorProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String bio,
        @Size(min = 1, message = "must not be empty") Set<@NotBlank String> tags
) {
}
