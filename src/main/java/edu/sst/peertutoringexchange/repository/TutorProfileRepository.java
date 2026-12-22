package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    // Check contact email (case-insensitive)
    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    // Find profiles by tag: complete tag match, case-insensitive, each profile returned once
    @Query("select distinct p from TutorProfile p join p.tags t where lower(t) = lower(:tag)")
    List<TutorProfile> findDistinctByTag(@Param("tag") String tag);
}
