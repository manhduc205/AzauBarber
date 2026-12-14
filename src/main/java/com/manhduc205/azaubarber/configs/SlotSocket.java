package com.manhduc205.azaubarber.configs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class SlotSocket extends TextWebSocketHandler {
    public record Changed(LocalDate date) {}
    private final Set<WebSocketSession> clients = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        clients.add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        clients.remove(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        if ("ping".equals(message.getPayload())) send(session, "pong");
    }

    // Chỉ báo ngày có thay đổi sau khi MySQL đã commit, không phát thông tin khách.
    @TransactionalEventListener
    public void notifyClients(Changed event) {
        String date = event.date() == null ? "settings" : event.date().toString();
        for (var client : clients) send(client, date);
    }

    private void send(WebSocketSession client, String value) {
        try {
            synchronized (client) {
                if (client.isOpen()) client.sendMessage(new TextMessage(value));
            }
        } catch (IOException | IllegalStateException ex) {
            clients.remove(client);
            try {
                client.close();
            } catch (IOException ignored) {
                log.debug("WebSocket đã ngắt kết nối");
            }
        }
    }
}
