package org.acme;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Stand-in ChatModel so the reproducer doesn't need real LLM credentials.
 * The NPE under investigation occurs in prepareSystemMessage(...) before
 * the model is ever invoked — but if a fix changes timing, this still
 * returns a valid response.
 *
 * Registered as a CDI bean so that Quarkus's build-time check ("a ChatModel
 * bean was requested but no provider was configured") is satisfied without
 * needing a real provider extension on the classpath.
 */
@ApplicationScoped
public class FakeChatModel implements ChatModel {

    @Override
    public ChatResponse chat(ChatRequest chatRequest) {
        return ChatResponse.builder()
                .aiMessage(AiMessage.from("ok"))
                .build();
    }
}
