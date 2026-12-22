package edu.sst.peertutoringexchange.dto;

import java.util.Set;

public record TutorProfileResponse(
        Long id,
        String name,
        String email,
        String bio,
        Set<String> tags
) {
}
