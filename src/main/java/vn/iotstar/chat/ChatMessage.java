package vn.iotstar.chat;

import java.time.Instant;

public record ChatMessage(String messageId, String conversationId,
                          String sender, String content, Instant time) {}
