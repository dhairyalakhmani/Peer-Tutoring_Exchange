package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

// PUT: the full editable state is required.
public record TutoringOfferReplaceRequest(
        @NotBlank String title,
        @NotBlank String description,
        @NotEmpty Set<@NotBlank String> tags,
        @NotNull Long ownerId
) {
}
