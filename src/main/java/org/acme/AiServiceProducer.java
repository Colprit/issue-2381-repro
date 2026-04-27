package org.acme;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

public class AiServiceProducer {

    @Inject
    FakeChatModel chatModel;

    /**
     * Programmatic build with a single shared ChatMemory and NO ChatMemoryProvider
     * and NO @MemoryId parameter on the interface — the configuration that triggers
     * the NPE when the service is invoked from inside an active Arc request scope.
     */
    @Produces
    @ApplicationScoped
    public MyAiService myAiService() {
        return AiServices.builder(MyAiService.class)
                .chatModel(chatModel)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
                .systemMessageProvider(memoryId -> "You are helpful.")
                .build();
    }
}
