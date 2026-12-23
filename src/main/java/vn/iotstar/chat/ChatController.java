package vn.iotstar.chat;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class ChatController {

    public record Incoming(String content) {}

    // Lưu trong RAM: khởi động lại server là mất
    private final Map<String, List<ChatMessage>> store = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate broker;

    public ChatController(SimpMessagingTemplate broker) {
        this.broker = broker;
    }

    @MessageMapping("/customer.send/{id}")
    public void fromCustomer(@DestinationVariable("id") String id, Incoming in) {
        publish(id, "CUSTOMER", in);
    }

    @MessageMapping("/admin.send/{id}")
    public void fromAdmin(@DestinationVariable("id") String id, Incoming in) {
        publish(id, "ADMIN", in);
    }

    private void publish(String id, String sender, Incoming in) {
        if (!id.matches("[0-9a-f-]{36}") || in.content() == null) return;
        String text = in.content().strip();
        if (text.isEmpty() || text.length() > 1000) return;

        ChatMessage msg = new ChatMessage(UUID.randomUUID().toString(), id,
                sender, text, Instant.now());
        store.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(msg);
        broker.convertAndSend("/topic/chat/" + id, msg);
        broker.convertAndSend("/topic/admin", msg);
    }

    @GetMapping("/api/chat/{id}/history")
    public List<ChatMessage> history(@PathVariable("id") String id) {
        return store.getOrDefault(id, List.of());
    }

    @GetMapping("/api/admin/conversations")
    public Map<String, List<ChatMessage>> conversations() {
        return store;
    }
}
