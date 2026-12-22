package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class TutorProfileService {

    private final TutorProfileRepository tutorProfileRepository;

    public TutorProfileService(TutorProfileRepository tutorProfileRepository) {
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);

        TutorProfile profile = new TutorProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio().trim());
        profile.getTags().addAll(normalizeTags(request.tags()));

        return toResponse(tutorProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> findAll() {
        return tutorProfileRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    // PUT: replaces the full editable state; the generated ID is preserved.
    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio().trim());
        profile.getTags().clear();
        profile.getTags().addAll(normalizeTags(request.tags()));

        return toResponse(tutorProfileRepository.save(profile));
    }

    // PATCH: changes only supplied fields; a missing field or an explicit null leaves the value unchanged.
    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);

        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = request.email().trim();
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }
        if (request.tags() != null) {
            profile.getTags().clear();
            profile.getTags().addAll(normalizeTags(request.tags()));
        }

        return toResponse(tutorProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tutorProfileRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private TutorProfile getProfile(Long id) {
        return tutorProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Tutor profile " + id + " not found"));
    }

    // 409 if another profile already uses this email (case-insensitive). currentId is null on create.
    private void ensureEmailAvailable(String email, Long currentId) {
        tutorProfileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Contact email " + email + " is already in use");
                });
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            result.add(tag.trim());
        }
        return result;
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                new LinkedHashSet<>(profile.getTags())
        );
    }
}
