package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import ba.prakse.company.dto.ApiModels.Internship;
import ba.prakse.company.dto.ApiModels.Technology;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Ovdje otvaram formu za novi ili postojeći nacrt i šaljem sačuvane podatke backendu.
@WebServlet({"/internships/new", "/internships/edit"})
public class DraftInternshipServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if ("/internships/new".equals(request.getServletPath())) {
            showForm(request, response, new DraftForm(), null);
            return;
        }

        Long internshipId = positiveId(request.getParameter("id"));
        if (internshipId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            Internship internship = Support.api(getServletContext()).internship(request.getSession(), internshipId);
            if (!"DRAFT".equals(internship.getStatus())) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            showForm(request, response, DraftForm.from(internship), internshipId);
        } catch (BackendException exception) {
            handleReadFailure(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Long internshipId = "/internships/edit".equals(request.getServletPath())
                ? positiveId(request.getParameter("id"))
                : null;
        if ("/internships/edit".equals(request.getServletPath()) && internshipId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        DraftForm form = DraftForm.from(request);
        try {
            List<Technology> technologies = Support.api(getServletContext()).technologies(request.getSession());
            String validationError = validate(form, technologies);
            if (validationError != null) {
                showForm(request, response, form, internshipId, technologies, validationError);
                return;
            }

            Map<String, Object> body = requestBody(form);
            if (internshipId == null) {
                Support.api(getServletContext()).createInternship(request.getSession(), body);
                response.sendRedirect(listUrl(request, "created"));
                return;
            }

            Internship existing = Support.api(getServletContext()).internship(request.getSession(), internshipId);
            if (!"DRAFT".equals(existing.getStatus())) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            Support.api(getServletContext()).updateInternship(request.getSession(), internshipId, body);
            response.sendRedirect(listUrl(request, "updated"));
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else if (exception.getStatusCode() == 404) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                showForm(request, response, form, internshipId, null, exception.getMessage());
            } else {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, DraftForm form, Long internshipId)
            throws IOException, ServletException {
        try {
            showForm(request, response, form, internshipId,
                    Support.api(getServletContext()).technologies(request.getSession()), null);
        } catch (BackendException exception) {
            handleReadFailure(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, DraftForm form, Long internshipId,
            List<Technology> technologies, String error) throws IOException, ServletException {
        try {
            request.setAttribute("form", form);
            request.setAttribute("technologies", technologies == null
                    ? Support.api(getServletContext()).technologies(request.getSession())
                    : technologies);
            request.setAttribute("internshipId", internshipId);
            request.setAttribute("edit", internshipId != null);
            request.setAttribute("error", error);
            request.setAttribute("page", Support.page(request.getParameter("page")));
            Support.view(request, response, "draft-form");
        } catch (BackendException exception) {
            handleReadFailure(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private String validate(DraftForm form, List<Technology> technologies) {
        if (form.getTitle().isBlank() || form.getTitle().length() > 200) {
            return "Naslov je obavezan i može imati najviše 200 znakova.";
        }
        if (form.getDescription().isBlank() || tooLong(form.getDescription())
                || tooLong(form.getRequirements()) || tooLong(form.getRestrictions())) {
            return "Opis je obavezan, a tekstualna polja mogu imati najviše 10.000 znakova.";
        }

        LocalDate periodStart = date(form.getPeriodStartDate());
        LocalDate periodEnd = date(form.getPeriodEndDate());
        LocalDate deadline = date(form.getApplicationDeadline());
        if (periodStart == null || periodEnd == null || deadline == null) {
            return "Unesite ispravne datume.";
        }
        if (periodEnd.isBefore(periodStart)) {
            return "Kraj perioda ne može biti prije početka.";
        }
        if (deadline.isAfter(periodStart)) {
            return "Rok prijave ne može biti nakon početka prakse.";
        }
        if (form.isInvalidTechnologyId() || form.getTechnologyIds().isEmpty() || form.getTechnologyIds().size() > 50) {
            return "Izaberite između jedne i 50 tehnologija.";
        }
        Set<Long> availableTechnologyIds = technologies.stream()
                .map(Technology::getTechnologyId)
                .collect(java.util.stream.Collectors.toSet());
        if (!availableTechnologyIds.containsAll(form.getTechnologyIds())) {
            return "Izabrana tehnologija nije dostupna.";
        }
        return null;
    }

    private Map<String, Object> requestBody(DraftForm form) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", form.getTitle());
        body.put("description", form.getDescription());
        body.put("periodStartDate", form.getPeriodStartDate());
        body.put("periodEndDate", form.getPeriodEndDate());
        body.put("applicationDeadline", form.getApplicationDeadline());
        body.put("requirements", blankToNull(form.getRequirements()));
        body.put("restrictions", blankToNull(form.getRestrictions()));
        body.put("technologyIds", form.getTechnologyIds());
        return body;
    }

    private String listUrl(HttpServletRequest request, String notice) {
        int page = Support.page(request.getParameter("page"));
        return request.getContextPath() + "/internships?notice=" + notice + "&page=" + page;
    }

    private void handleReadFailure(HttpServletRequest request, HttpServletResponse response, BackendException exception)
            throws IOException {
        if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=expired");
        } else if (exception.getStatusCode() == 404) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } else {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }

    private Long positiveId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private LocalDate date(String value) {
        try {
            return value.isBlank() ? null : LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private boolean tooLong(String value) {
        return value.length() > 10_000;
    }

    private String blankToNull(String value) {
        return value.isBlank() ? null : value;
    }
}
