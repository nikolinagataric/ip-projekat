package ba.prakse.recommendation;

import ba.prakse.internship.InternshipBrowseService;
import ba.prakse.internship.InternshipNotFoundException;
import ba.prakse.internship.StudentInternshipDetail;
import ba.prakse.studentcv.StudentCvService;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// Ovdje pripremam CV i oglase, provjeravam AI ocjene i vraćam do pet najbolje rangiranih praksi.
@Service
public class RecommendationService {
    private final StudentCvService cvService;
    private final InternshipBrowseService browse;
    private final RecommendationModels models;
    private final int batchSize;
    private final Set<Long> inProgress = ConcurrentHashMap.newKeySet();

    public RecommendationService(StudentCvService cvService, InternshipBrowseService browse, RecommendationModels models,
            @Value("${app.ai.gemini.batch-size:10}") int batchSize) {
        if (batchSize < 1 || batchSize > 100) throw new IllegalArgumentException("Invalid recommendation batch size");
        this.cvService = cvService;
        this.browse = browse;
        this.models = models;
        this.batchSize = batchSize;
    }

    public List<Recommendation> recommend(long accountId) {
        if (!inProgress.add(accountId)) throw new RecommendationException(HttpStatus.CONFLICT, "Preporuke se već obrađuju.");
        try {
            var cv = cvService.get(accountId);
            var relevantCv = Map.of(
                    "skills", cv.skills().stream().map(item -> java.util.Arrays.asList(item.skillName(), item.proficiencyLevel())).toList(),
                    "interests", cv.interests().stream().map(item -> item.interestName()).toList(),
                    "qualifications", cv.qualifications().stream().map(item -> java.util.Arrays.asList(
                            item.qualificationType(), item.institutionName(), item.title(), item.startDate(), item.endDate(), item.description())).toList(),
                    "experiences", cv.experiences().stream().map(item -> java.util.Arrays.asList(
                            item.experienceType(), item.organizationName(), item.positionTitle(), item.startDate(), item.endDate(), item.description())).toList());
            List<StudentInternshipDetail> candidates = new ArrayList<>();
            int page = 0;
            while (true) {
                var result = browse.listStudentInternships(null, null, null, page++, 100);
                for (var item : result.items()) {
                    try { candidates.add(browse.getStudentInternship(item.internshipId())); }
                    catch (InternshipNotFoundException ignored) { }
                }
                if (result.items().size() < 100) break;
            }
            if (candidates.isEmpty()) return List.of();
            Map<Long, Recommendation> results = models.evaluate(model -> scoreBatches(model, relevantCv, candidates));
            return rankAvailable(results);
        } finally {
            inProgress.remove(accountId);
        }
    }

    private Map<Long, Recommendation> scoreBatches(RecommendationModel model, Object cv,
            List<StudentInternshipDetail> candidates) {
        Map<Long, Recommendation> results = new HashMap<>();
        for (int start = 0; start < candidates.size(); start += batchSize) {
            var batch = candidates.subList(start, Math.min(start + batchSize, candidates.size()));
            List<Map<String, Object>> payload = batch.stream().map(item -> {
                Map<String, Object> data = new java.util.LinkedHashMap<>();
                data.put("internshipId", item.internshipId()); data.put("title", item.title());
                data.put("description", item.description()); data.put("requirements", item.requirements());
                data.put("restrictions", item.restrictions()); data.put("technologies", item.technologies());
                return data;
            }).toList();
            JsonNode response = model.evaluate(cv, payload);
            if (response == null || !response.isArray() || response.size() != batch.size()) throw invalid();
            Map<Long, StudentInternshipDetail> expected = new HashMap<>();
            batch.forEach(item -> expected.put(item.internshipId(), item));
            for (JsonNode row : response) {
                JsonNode id = row.get("internshipId"), score = row.get("score"), explanation = row.get("explanation");
                if (id == null || !id.isIntegralNumber() || !id.canConvertToLong() || score == null
                        || !score.isNumber() || !Double.isFinite(score.doubleValue()) || score.doubleValue() < 0
                        || score.doubleValue() > 1 || explanation == null || !explanation.isTextual()
                        || explanation.asText().isBlank() || explanation.asText().length() > 1000) throw invalid();
                StudentInternshipDetail item = expected.remove(id.longValue());
                if (item == null) throw invalid();
                results.put(item.internshipId(), new Recommendation(item.internshipId(), item.title(),
                        item.companyName(), score.doubleValue(), explanation.asText().trim()));
            }
            if (!expected.isEmpty()) throw invalid();
        }
        return results;
    }

    private List<Recommendation> rankAvailable(Map<Long, Recommendation> results) {
        List<Recommendation> ordered = results.values().stream()
                .sorted(Comparator.comparingDouble(Recommendation::score).reversed()
                        .thenComparingLong(Recommendation::internshipId)).toList();
        List<Recommendation> available = new ArrayList<>();
        for (Recommendation item : ordered) {
            try {
                var current = browse.getStudentInternship(item.internshipId());
                available.add(new Recommendation(current.internshipId(), current.title(), current.companyName(),
                        item.score(), item.explanation()));
                if (available.size() == 5) break;
            } catch (InternshipNotFoundException ignored) { }
        }
        return available;
    }

    private RecommendationException invalid() {
        return new RecommendationException(HttpStatus.BAD_GATEWAY, "AI servis je vratio neispravan ili nepotpun odgovor.");
    }
    public record Recommendation(long internshipId, String title, String companyName, double score, String explanation) { }
}
