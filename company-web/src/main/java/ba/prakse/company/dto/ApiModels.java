package ba.prakse.company.dto;

import java.util.List;
import java.util.Map;

// Ovdje su modeli JSON podataka koje kompanijski portal razmjenjuje s backendom.
public final class ApiModels {
    private ApiModels() {
    }

    public static class Csrf {
        private String token;
        private String headerName;

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }
    }

    public static class Me {
        private long accountId;
        private String username;
        private String role;
        private String displayName;

        public long getAccountId() {
            return accountId;
        }

        public void setAccountId(long accountId) {
            this.accountId = accountId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }
    }

    public static class Error {
        private String error;

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }
    }

    public static class Page<T> {
        private List<T> items;
        private int page;
        private int size;
        private long total;

        public List<T> getItems() {
            return items;
        }

        public void setItems(List<T> items) {
            this.items = items;
        }

        public int getPage() {
            return page;
        }

        public void setPage(int page) {
            this.page = page;
        }

        public int getSize() {
            return size;
        }

        public void setSize(int size) {
            this.size = size;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }
    }

    public static class InternshipSummary {
        private long internshipId;
        private String title;
        private String periodStartDate;
        private String periodEndDate;
        private String applicationDeadline;
        private String status;

        public long getInternshipId() {
            return internshipId;
        }

        public void setInternshipId(long internshipId) {
            this.internshipId = internshipId;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getPeriodStartDate() {
            return periodStartDate;
        }

        public void setPeriodStartDate(String periodStartDate) {
            this.periodStartDate = periodStartDate;
        }

        public String getPeriodEndDate() {
            return periodEndDate;
        }

        public void setPeriodEndDate(String periodEndDate) {
            this.periodEndDate = periodEndDate;
        }

        public String getApplicationDeadline() {
            return applicationDeadline;
        }

        public void setApplicationDeadline(String applicationDeadline) {
            this.applicationDeadline = applicationDeadline;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    public static class Internship extends InternshipSummary {
        private String description;
        private String requirements;
        private String restrictions;
        private List<Technology> technologies;

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getRequirements() {
            return requirements;
        }

        public void setRequirements(String requirements) {
            this.requirements = requirements;
        }

        public String getRestrictions() {
            return restrictions;
        }

        public void setRestrictions(String restrictions) {
            this.restrictions = restrictions;
        }

        public List<Technology> getTechnologies() {
            return technologies;
        }

        public void setTechnologies(List<Technology> technologies) {
            this.technologies = technologies;
        }
    }

    public static class Technology {
        private long technologyId;
        private String name;

        public long getTechnologyId() {
            return technologyId;
        }

        public void setTechnologyId(long technologyId) {
            this.technologyId = technologyId;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class Application {
        private long applicationId;
        private long internshipId;
        private String internshipTitle;
        private String firstName;
        private String lastName;
        private String indexNumber;
        private String status;
        private String periodStartDate;
        private String periodEndDate;
        private String appliedAt;
        private String decisionAt;
        private Map<String, Object> placement;

        public long getApplicationId() { return applicationId; }
        public void setApplicationId(long applicationId) { this.applicationId = applicationId; }
        public long getInternshipId() { return internshipId; }
        public void setInternshipId(long internshipId) { this.internshipId = internshipId; }
        public String getInternshipTitle() { return internshipTitle; }
        public void setInternshipTitle(String internshipTitle) { this.internshipTitle = internshipTitle; }
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        public String getIndexNumber() { return indexNumber; }
        public void setIndexNumber(String indexNumber) { this.indexNumber = indexNumber; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getPeriodStartDate() { return periodStartDate; }
        public void setPeriodStartDate(String periodStartDate) { this.periodStartDate = periodStartDate; }
        public String getPeriodEndDate() { return periodEndDate; }
        public void setPeriodEndDate(String periodEndDate) { this.periodEndDate = periodEndDate; }
        public String getAppliedAt() { return appliedAt; }
        public void setAppliedAt(String appliedAt) { this.appliedAt = appliedAt; }
        public String getDecisionAt() { return decisionAt; }
        public void setDecisionAt(String decisionAt) { this.decisionAt = decisionAt; }
        public Map<String, Object> getPlacement() { return placement; }
        public void setPlacement(Map<String, Object> placement) { this.placement = placement; }
    }

    public static class ApplicationDetail {
        private Application application;
        private Map<String, Object> cv;

        public Application getApplication() { return application; }
        public void setApplication(Application application) { this.application = application; }
        public Map<String, Object> getCv() { return cv; }
        public void setCv(Map<String, Object> cv) { this.cv = cv; }
    }
}
