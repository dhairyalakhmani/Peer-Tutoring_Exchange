package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class TutoringOfferService {

    private final TutoringOfferRepository tutoringOfferRepository;
    private final TutorProfileRepository tutorProfileRepository;

    public TutoringOfferService(TutoringOfferRepository tutoringOfferRepository,
                                TutorProfileRepository tutorProfileRepository) {
        this.tutoringOfferRepository = tutoringOfferRepository;
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = getOwner(request.ownerId());

        TutoringOffer offer = new TutoringOffer();
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.getTags().addAll(normalizeTags(request.tags()));
        offer.setOwner(owner);

        return toResponse(tutoringOfferRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findAll() {
        return tutoringOfferRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    // PUT: replaces the full editable state; the generated ID is preserved.
    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        TutorProfile owner = getOwner(request.ownerId());

        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.getTags().clear();
        offer.getTags().addAll(normalizeTags(request.tags()));
        offer.setOwner(owner);

        return toResponse(tutoringOfferRepository.save(offer));
    }

    // PATCH: changes only supplied fields; a missing field or an explicit null leaves the value unchanged.
    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);

        if (request.title() != null) {
            offer.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            offer.getTags().clear();
            offer.getTags().addAll(normalizeTags(request.tags()));
        }
        if (request.ownerId() != null) {
            offer.setOwner(getOwner(request.ownerId()));
        }

        return toResponse(tutoringOfferRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tutoringOfferRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    // Checks that the profile exists (404 otherwise) before retrieving its listings.
    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (!tutorProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor profile " + ownerId + " not found");
        }
        return tutoringOfferRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private TutoringOffer getOffer(Long id) {
        return tutoringOfferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Tutoring offer " + id + " not found"));
    }

    private TutorProfile getOwner(Long ownerId) {
        return tutorProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Tutor profile " + ownerId + " not found"));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            result.add(tag.trim());
        }
        return result;
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                new LinkedHashSet<>(offer.getTags()),
                offer.getOwner().getId()
        );
    }
}
