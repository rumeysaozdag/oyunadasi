package com.oyunadasi.repository;

import com.oyunadasi.entity.Friendship;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    @Query("""
            SELECT f FROM Friendship f
            JOIN FETCH f.requester
            JOIN FETCH f.addressee
            WHERE (f.requester.id = :userA AND f.addressee.id = :userB)
               OR (f.requester.id = :userB AND f.addressee.id = :userA)
            """)
    Optional<Friendship> findBetweenUsers(@Param("userA") Long userA, @Param("userB") Long userB);

    @Query("""
            SELECT f FROM Friendship f
            JOIN FETCH f.requester
            JOIN FETCH f.addressee
            WHERE f.status = 'ACCEPTED'
              AND (f.requester.id = :userId OR f.addressee.id = :userId)
            ORDER BY f.createdAt DESC
            """)
    List<Friendship> findAcceptedForUser(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"requester", "addressee"})
    List<Friendship> findByAddresseeIdAndStatusOrderByCreatedAtDesc(Long addresseeId, String status);

    @EntityGraph(attributePaths = {"requester", "addressee"})
    List<Friendship> findByRequesterIdAndStatusOrderByCreatedAtDesc(Long requesterId, String status);
}
