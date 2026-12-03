package ba.prakse.recommendation;

import ba.prakse.auth.AccountPrincipal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// Ovdje prijavljeni student pokreće izračun svojih preporuka.
@RestController
public class RecommendationController {
    private final RecommendationService service;
    public RecommendationController(RecommendationService service) { this.service = service; }
    @PostMapping("/api/student/recommendations")
    public ResponseEntity<List<RecommendationService.Recommendation>> recommend(@AuthenticationPrincipal AccountPrincipal user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.recommend(user.accountId()));
    }
}
