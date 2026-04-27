# Reproducer for quarkiverse/quarkus-langchain4j#2381

`NullPointerException` in `ChatMemoryService` when programmatic
`AiServices.builder()` uses `.chatMemory(...)` (single shared memory, no
provider, no `@MemoryId`) and the service is invoked from inside an active
Arc request scope.

## Versions

| Component | Version |
| --- | --- |
| `io.quarkiverse.langchain4j:quarkus-langchain4j-core` | `1.4.2` |
| `dev.langchain4j:langchain4j-bom` (overridden) | `1.9.1` |
| Quarkus | `3.20.2.2` |
| Java | `21+` (originally observed on 25) |

No real LLM provider extension is needed — `FakeChatModel` and
`FakeEmbeddingModel` are CDI beans that satisfy quarkus-langchain4j's
build-time presence checks. The NPE happens inside `prepareSystemMessage`
*before* the model is ever called, so the fake's response is irrelevant.

## Run

```bash
./mvnw quarkus:dev
```

In another shell:

```bash
curl -i http://localhost:8080/ask
```

## Expected

`200 OK` with body `ok`.

## Actual

`500 Internal Server Error`. The Quarkus log shows:

```
java.lang.NullPointerException
    at java.base/java.util.Objects.requireNonNull(Objects.java:220)
    at dev.langchain4j.service.memory.ChatMemoryService.getOrCreateChatMemory(ChatMemoryService.java:38)
    at io.quarkiverse.langchain4j.runtime.aiservice.AiServiceMethodImplementationSupport.prepareSystemMessage(AiServiceMethodImplementationSupport.java:870)
    at io.quarkiverse.langchain4j.runtime.aiservice.AiServiceMethodImplementationSupport.doImplement(AiServiceMethodImplementationSupport.java:190)
    at io.quarkiverse.langchain4j.runtime.aiservice.AiServiceMethodImplementationSupport.implement(AiServiceMethodImplementationSupport.java:169)
    at org.acme.MyAiService$$QuarkusImpl.ask(Unknown Source)
    ...
    at org.acme.AskResource.ask(AskResource.java:23)
    ...
```

## Why it happens

`AiServiceMethodImplementationSupport.memoryId(...)` is fed
`context.hasChatMemory()` for its parameter named `hasChatMemoryProvider`.
That value is `true` for both `.chatMemory(...)` and `.chatMemoryProvider(...)`,
so the `DefaultMemoryIdProvider` chain runs even in single-memory mode.
`RequestScopeStateDefaultMemoryIdProvider` then returns the active
request-context state as the id, which is never reference-equal to
`ChatMemoryService.DEFAULT`. Upstream `ChatMemoryService` falls through to
`chatMemories.computeIfAbsent(memoryId, chatMemoryProvider::get)` — and
`chatMemoryProvider` is `null` in single-memory mode → NPE.

## Variants that work

Confirmed against this same project:

1. **Use `.chatMemoryProvider(...)`**: change the producer in
   `AiServiceProducer.java` from
   `.chatMemory(MessageWindowChatMemory.withMaxMessages(20))` to
   `.chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(20))`.
   `curl /ask` then returns `200 ok`.
2. **Add an explicit `@MemoryId` parameter** to `MyAiService.ask` and pass
   `dev.langchain4j.service.memory.ChatMemoryService.DEFAULT`.
3. **Call `svc.ask(...)` outside an active request scope** (e.g. from
   `@PostConstruct`/`main`) — `RequestScopeStateDefaultMemoryIdProvider`
   returns `null` when no request context is active, so the chain falls
   through to the `"default"` literal.

## Notes about this repro vs a typical app

In a typical Quarkus-LangChain4j app, the AiService interface is annotated
with `@SystemMessage`/`@UserMessage` (and usually `@RegisterAiService`).
This reproducer instead wires the system message through
`AiServices.builder().systemMessageProvider(...)` and leaves the interface
plain. The reason: quarkus-langchain4j's deployment processor *implicitly*
treats any interface carrying `@SystemMessage`/`@UserMessage` as
`@RegisterAiService`, which then requires a build-time-resolved
`SelectedChatModelProviderBuildItem` — i.e. a real provider extension on
the classpath. Removing those annotations keeps the reproducer free of any
provider extension while still exercising the exact same runtime code path
(`AiServiceMethodImplementationSupport.implement` →
`prepareSystemMessage` → `ChatMemoryService.getOrCreateChatMemory`) that
NPE's in the issue.
