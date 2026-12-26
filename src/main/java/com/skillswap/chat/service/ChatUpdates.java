package com.skillswap.chat.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ChatUpdates {
    private final SimpMessagingTemplate broker;

    public ChatUpdates(SimpMessagingTemplate broker) { this.broker = broker; }

    @TransactionalEventListener
    public void deliver(ChatService.InboxChanged event) {
        broker.convertAndSendToUser(Long.toString(event.member()), "/queue/chat", "changed");
    }
}
