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
}
