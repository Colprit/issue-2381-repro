package org.acme;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/ask")
public class AskResource {

    @Inject
    MyAiService svc;

    /**
     * Hitting this endpoint guarantees an active Arc request context — which is
     * what RequestScopeStateDefaultMemoryIdProvider keys off, triggering the NPE
     * in upstream ChatMemoryService#getOrCreateChatMemory.
     */
    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String ask() {
        return svc.ask("hello");
    }
}
