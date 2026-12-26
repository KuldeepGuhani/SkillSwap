package com.skillswap.chat.entity;

import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chat_messages", indexes = @Index(columnList = "recipient_id,sender_id,id"))
public class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id")
    private User sender;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;
    @Column(nullable = false, length = 2000)
    private String body;
    @Column(nullable = false)
    private Instant sentAt;
    private Instant readAt;

    protected ChatMessage() {}

    public ChatMessage(User sender, User recipient, String body) {
        this.sender = sender;
        this.recipient = recipient;
        this.body = body;
        sentAt = Instant.now();
    }

    public Long getId() { return id; }
    public long getSenderId() { return sender.getId(); }
    public long getRecipientId() { return recipient.getId(); }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
}
