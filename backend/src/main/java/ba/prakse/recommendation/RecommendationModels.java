package ba.prakse.recommendation;

import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

// Ovdje biram podešeni AI servis i njegovu rezervu ako prvi servis zakaže.
@Component
class RecommendationModels {
    private static final Logger log = LoggerFactory.getLogger(RecommendationModels.class);

    private final GeminiClient gemini;
    private final GroqClient groq;
    private final boolean preferGroq;

    RecommendationModels(GeminiClient gemini, GroqClient groq,
            @Value("${app.ai.recommendations.provider:gemini}") String provider) {
        if (!provider.equals("gemini") && !provider.equals("groq")) {
            throw new IllegalArgumentException("Recommendation provider must be gemini or groq");
        }
        this.gemini = gemini;
        this.groq = groq;
        this.preferGroq = provider.equals("groq");
    }

    <T> T evaluate(Function<RecommendationModel, T> evaluation) {
        RecommendationModel primary = preferGroq ? groq : gemini;
        RecommendationModel backup = preferGroq ? gemini : groq;
        boolean backupConfigured = preferGroq ? gemini.isConfigured() : groq.isConfigured();
        try {
            return evaluation.apply(primary);
        } catch (RecommendationException exception) {
            if (!backupConfigured || Thread.currentThread().isInterrupted()
                    || (exception.status() != HttpStatus.SERVICE_UNAVAILABLE
                    && exception.status() != HttpStatus.TOO_MANY_REQUESTS
                    && exception.status() != HttpStatus.BAD_GATEWAY)) {
                throw exception;
            }
            log.info("Switching recommendation provider after HTTP {}", exception.status().value());
            return evaluation.apply(backup);
        }
    }
}
