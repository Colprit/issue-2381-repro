package org.acme;

/**
 * Deliberately *not* annotated with @SystemMessage/@UserMessage so that
 * quarkus-langchain4j's build-time auto-discovery does NOT treat this as
 * an implicitly registered AiService — the prompts are wired in via
 * AiServices.builder(...) in {@link AiServiceProducer}.
 *
 * The bug being reproduced does not depend on annotations on the
 * interface; it depends on the programmatic builder being invoked with
 * .chatMemory(...) (single shared memory, no ChatMemoryProvider, no
 * @MemoryId parameter) and the resulting service being called from
 * within an active Arc request scope.
 */
public interface MyAiService {

    String ask(String question);
}
