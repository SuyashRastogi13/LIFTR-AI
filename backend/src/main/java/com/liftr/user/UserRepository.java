package com.liftr.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data writes the SQL for these methods from their names. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(com.liftr.user.Role role);

    long countByCreatedAtAfter(java.time.Instant since);

    java.util.List<User> findTop200ByOrderByCreatedAtDesc();

    // Guest-mode accounts are left out of the admin numbers and list.
    long countByGuestExpiresAtIsNull();

    long countByGuestExpiresAtIsNullAndCreatedAtAfter(java.time.Instant since);

    java.util.List<User> findTop200ByGuestExpiresAtIsNullOrderByCreatedAtDesc();

    java.util.List<User> findByGuestExpiresAtBefore(java.time.Instant time);

    /** One SQL DELETE; the database's ON DELETE CASCADE removes the user's logs, plans and chats with it. */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("delete from User u where u.id = :id")
    int deleteWithEverything(@org.springframework.data.repository.query.Param("id") Long id);
}
