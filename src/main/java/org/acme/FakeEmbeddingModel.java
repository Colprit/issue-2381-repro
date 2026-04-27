package org.acme;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

/**
 * Stub EmbeddingModel just to satisfy quarkus-langchain4j's build-time check
 * that an EmbeddingModel bean exists when something on the classpath asks
 * for one. Not actually exercised by this reproducer.
 */
@ApplicationScoped
public class FakeEmbeddingModel implements EmbeddingModel {

    @Override
    public Response<List<Embedding>> embedAll(List<TextSegment> textSegments) {
        return Response.from(textSegments.stream()
                .map(t -> Embedding.from(new float[] { 0.0f }))
                .toList());
    }
}
