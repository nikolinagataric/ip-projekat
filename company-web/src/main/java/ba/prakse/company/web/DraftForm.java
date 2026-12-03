package ba.prakse.company.web;

import ba.prakse.company.dto.ApiModels.Internship;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

// Ovdje držim unos iz forme nacrta da ga mogu ponovo prikazati ako provjera ne prođe.
public final class DraftForm {
    private String title = "";
    private String description = "";
    private String requirements = "";
    private String restrictions = "";
    private String periodStartDate = "";
    private String periodEndDate = "";
    private String applicationDeadline = "";
    private List<Long> technologyIds = List.of();
    private boolean invalidTechnologyId;

    public static DraftForm from(HttpServletRequest request) {
        DraftForm form = new DraftForm();
        form.title = text(request, "title");
        form.description = text(request, "description");
        form.requirements = text(request, "requirements");
        form.restrictions = text(request, "restrictions");
        form.periodStartDate = text(request, "periodStartDate");
        form.periodEndDate = text(request, "periodEndDate");
        form.applicationDeadline = text(request, "applicationDeadline");

        ArrayList<Long> technologyIds = new ArrayList<>();
        String[] selected = request.getParameterValues("technologyIds");
        if (selected != null) {
            for (String value : selected) {
                try {
                    long technologyId = Long.parseLong(value);
                    if (technologyId < 1 || technologyIds.contains(technologyId)) {
                        form.invalidTechnologyId = true;
                    } else {
                        technologyIds.add(technologyId);
                    }
                } catch (NumberFormatException exception) {
                    form.invalidTechnologyId = true;
                }
            }
        }
        form.technologyIds = List.copyOf(technologyIds);
        return form;
    }

    public static DraftForm from(Internship internship) {
        DraftForm form = new DraftForm();
        form.title = emptyIfNull(internship.getTitle());
        form.description = emptyIfNull(internship.getDescription());
        form.requirements = emptyIfNull(internship.getRequirements());
        form.restrictions = emptyIfNull(internship.getRestrictions());
        form.periodStartDate = emptyIfNull(internship.getPeriodStartDate());
        form.periodEndDate = emptyIfNull(internship.getPeriodEndDate());
        form.applicationDeadline = emptyIfNull(internship.getApplicationDeadline());
        form.technologyIds = internship.getTechnologies().stream()
                .map(technology -> technology.getTechnologyId())
                .toList();
        return form;
    }

    private static String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getRequirements() {
        return requirements;
    }

    public String getRestrictions() {
        return restrictions;
    }

    public String getPeriodStartDate() {
        return periodStartDate;
    }

    public String getPeriodEndDate() {
        return periodEndDate;
    }

    public String getApplicationDeadline() {
        return applicationDeadline;
    }

    public List<Long> getTechnologyIds() {
        return technologyIds;
    }

    public boolean isInvalidTechnologyId() {
        return invalidTechnologyId;
    }
}
