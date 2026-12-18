package com.liftr.ai.history;

import com.liftr.ai.AiGateway;
import com.liftr.ai.history.ConversationDtos.ConversationResponse;
import com.liftr.ai.history.ConversationDtos.ConversationSummary;
import com.liftr.ai.history.ConversationDtos.MessageResponse;
import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Saved coach chats. Every lookup is "by id AND user", so one user can never
 * read or delete another user's chat (it simply looks like it doesn't exist).
 */
@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    /** A long chat gets slow and costly to send as context; past this, start a new one. */
    public static final int MAX_MESSAGES = 200;

    private final AiConversationRepository conversations;
    private final AiMessageRepository messages;
    private final UserRepository userRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ConversationSummary> list(Long userId) {
        return conversations.findTop50ByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(c -> new ConversationSummary(c.getId(), c.getTitle(), c.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationResponse get(Long userId, Long id) {
        AiConversation c = owned(userId, id);
        List<MessageResponse> list = messages.findByConversationIdOrderByIdAsc(c.getId()).stream()
                .map(m -> new MessageResponse(m.getId(), m.getRole().name(), m.getContent(),
                        "FALLBACK".equals(m.getSource()), m.getCreatedAt()))
                .toList();
        return new ConversationResponse(c.getId(), c.getTitle(), c.getUpdatedAt(), list);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        AiConversation c = owned(userId, id);
        // The database would cascade too, but deleting through JPA keeps Hibernate's view consistent.
        messages.deleteAll(messages.findByConversationIdOrderByIdAsc(c.getId()));
        conversations.delete(c);
    }

    /** The last `max` turns of a chat, oldest first, for the model's context. Checks ownership. */
    @Transactional(readOnly = true)
    public List<AiGateway.Turn> recentTurns(Long userId, Long id, int max) {
        AiConversation c = owned(userId, id);
        List<AiMessage> all = messages.findByConversationIdOrderByIdAsc(c.getId());
        if (all.size() >= MAX_MESSAGES) {
            throw new BadRequestException("This chat is full. Start a new chat to keep going.");
        }
        return all.subList(Math.max(0, all.size() - max), all.size()).stream()
                .map(m -> new AiGateway.Turn(m.getRole() == AiMessage.Role.USER, m.getContent()))
                .toList();
    }

    /**
     * Saves a question and its answer. A null id starts a new chat titled after the
     * first question. Returns the chat's id.
     */
    @Transactional
    public Long save(Long userId, Long conversationId, String question, String answer, String source) {
        AiConversation c;
        if (conversationId == null) {
            c = new AiConversation();
            c.setUser(userRepository.getReferenceById(userId));
            c.setTitle(title(question));
        } else {
            c = owned(userId, conversationId);
        }
        c.setUpdatedAt(clock.instant());
        conversations.save(c);
        messages.save(message(c, AiMessage.Role.USER, question, null));
        messages.save(message(c, AiMessage.Role.COACH, answer, source));
        return c.getId();
    }

    private AiConversation owned(Long userId, Long id) {
        return conversations.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Chat not found"));
    }

    private static AiMessage message(AiConversation c, AiMessage.Role role, String text, String source) {
        AiMessage m = new AiMessage();
        m.setConversation(c);
        m.setRole(role);
        m.setContent(text.length() > 8000 ? text.substring(0, 8000) : text);
        m.setSource(source);
        return m;
    }

    static String title(String question) {
        String t = question.strip().replaceAll("\\s+", " ");
        return t.length() <= 60 ? t : t.substring(0, 57).strip() + "...";
    }
}
