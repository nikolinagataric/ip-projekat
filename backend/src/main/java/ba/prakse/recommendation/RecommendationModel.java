package ba.prakse.recommendation;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

// Ovdje definišem kako servis preporuka predaje CV i oglase bilo kojem AI klijentu.
@FunctionalInterface
interface RecommendationModel {
    JsonNode evaluate(Object cv, List<?> internships);
}
