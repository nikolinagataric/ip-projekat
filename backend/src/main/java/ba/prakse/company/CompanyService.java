package ba.prakse.company;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import ba.prakse.common.PageResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje kreiram kompaniju i njen nalog te provjeravam pravila promjene aktivnosti.
@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public CompanyService(CompanyRepository companyRepository, PasswordEncoder passwordEncoder) {
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResponse<CompanySummary> list(String query, int page, int size) {
        String normalizedQuery = query == null ? null : query.trim();
        if (normalizedQuery != null && normalizedQuery.isEmpty()) {
            normalizedQuery = null;
        }

        long total = companyRepository.count(normalizedQuery);
        List<CompanySummary> companies = companyRepository.findPage(
                normalizedQuery,
                size,
                (long) page * size
        );
        return new PageResponse<>(companies, page, size, total);
    }

    @Transactional
    public CompanySummary create(CreateCompanyRequest request) {
        String companyName = request.companyName().trim();
        String username = request.username().trim();
        String password = request.password();

        if (companyName.isEmpty() || username.isEmpty()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCompanyRequestException();
        }

        boolean active = request.active() == null || request.active();
        long accountId;
        try {
            accountId = companyRepository.createAccount(
                    username,
                    passwordEncoder.encode(password),
                    active,
                    LocalDateTime.now(ZoneOffset.UTC)
            );
        } catch (DuplicateKeyException exception) {
            throw new UsernameAlreadyTakenException();
        }
        long companyId = companyRepository.createCompany(accountId, companyName);
        return companyRepository.findById(companyId).orElseThrow(CompanyNotFoundException::new);
    }

    @Transactional
    public CompanySummary changeActivation(long companyId, boolean active) {
        companyRepository.findById(companyId).orElseThrow(CompanyNotFoundException::new);
        if (companyRepository.updateActivation(companyId, active) != 1) {
            throw new CompanyNotFoundException();
        }
        return companyRepository.findById(companyId).orElseThrow(CompanyNotFoundException::new);
    }
}
