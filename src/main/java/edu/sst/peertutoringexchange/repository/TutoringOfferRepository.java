package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    // Find listings by tag: complete tag match, case-insensitive, each listing returned once
    @Query("select distinct o from TutoringOffer o join o.tags t where lower(t) = lower(:tag)")
    List<TutoringOffer> findDistinctByTag(@Param("tag") String tag);

    // Find listings by owner (derived from the "owner" relationship field and its "id")
    List<TutoringOffer> findByOwner_Id(Long ownerId);
}
