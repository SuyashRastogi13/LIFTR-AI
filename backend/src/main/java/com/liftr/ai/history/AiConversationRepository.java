package com.liftr.ai.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {

    Optional<AiConversation> findByIdAndUserId(Long id, Long userId);

    List<AiConversation> findTop50ByUserIdOrderByUpdatedAtDesc(Long userId);

    List<AiConversation> findByUserIdOrderByCreatedAtAsc(Long userId);

}
