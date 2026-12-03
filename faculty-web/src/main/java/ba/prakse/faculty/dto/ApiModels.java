package ba.prakse.faculty.dto;

import java.util.List;

// Ovdje su modeli JSON podataka koje fakultetski portal razmjenjuje s backendom.
public final class ApiModels {

    private ApiModels() {
    }

    public static class Csrf {

        private String token;
        private String headerName;

        public String getToken() {
            return token;
        }

        public void setToken(String value) {
            token = value;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String value) {
            headerName = value;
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

        public void setAccountId(long value) {
            accountId = value;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String value) {
            username = value;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String value) {
            role = value;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String value) {
            displayName = value;
        }
    }

    public static class Error {

        private String error;

        public String getError() {
            return error;
        }

        public void setError(String value) {
            error = value;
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

        public void setItems(List<T> value) {
            items = value;
        }

        public int getPage() {
            return page;
        }

        public void setPage(int value) {
            page = value;
        }

        public int getSize() {
            return size;
        }

        public void setSize(int value) {
            size = value;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long value) {
            total = value;
        }
    }

    public static class Company {

        private long companyId;
        private String companyName;
        private String username;
        private boolean active;

        public long getCompanyId() {
            return companyId;
        }

        public void setCompanyId(long value) {
            companyId = value;
        }

        public String getCompanyName() {
            return companyName;
        }

        public void setCompanyName(String value) {
            companyName = value;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String value) {
            username = value;
        }

        public boolean isActive() {
            return active;
        }

        public void setActive(boolean value) {
            active = value;
        }
    }

    public static class Technology {

        private long technologyId;
        private String name;

        public long getTechnologyId() {
            return technologyId;
        }

        public void setTechnologyId(long value) {
            technologyId = value;
        }

        public String getName() {
            return name;
        }

        public void setName(String value) {
            name = value;
        }
    }

    public static class Internship {

        private long internshipId;
        private long companyId;
        private String title;
        private String companyName;
        private String periodStartDate;
        private String periodEndDate;
        private String applicationDeadline;
        private String status;
        private boolean companyActive;
        private List<Technology> technologies;

        public long getInternshipId() {
            return internshipId;
        }

        public void setInternshipId(long value) {
            internshipId = value;
        }

        public long getCompanyId() {
            return companyId;
        }

        public void setCompanyId(long value) {
            companyId = value;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String value) {
            title = value;
        }

        public String getCompanyName() {
            return companyName;
        }

        public void setCompanyName(String value) {
            companyName = value;
        }

        public String getPeriodStartDate() {
            return periodStartDate;
        }

        public void setPeriodStartDate(String value) {
            periodStartDate = value;
        }

        public String getPeriodEndDate() {
            return periodEndDate;
        }

        public void setPeriodEndDate(String value) {
            periodEndDate = value;
        }

        public String getApplicationDeadline() {
            return applicationDeadline;
        }

        public void setApplicationDeadline(String value) {
            applicationDeadline = value;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String value) {
            status = value;
        }

        public boolean isCompanyActive() {
            return companyActive;
        }

        public void setCompanyActive(boolean value) {
            companyActive = value;
        }

        public List<Technology> getTechnologies() {
            return technologies;
        }

        public void setTechnologies(List<Technology> value) {
            technologies = value;
        }
    }

    public static class InternshipDetail extends Internship {

        private String description;
        private String requirements;
        private String restrictions;
        private String publishedAt;
        private String createdAt;
        private String updatedAt;

        public String getDescription() {
            return description;
        }

        public void setDescription(String value) {
            description = value;
        }

        public String getRequirements() {
            return requirements;
        }

        public void setRequirements(String value) {
            requirements = value;
        }

        public String getRestrictions() {
            return restrictions;
        }

        public void setRestrictions(String value) {
            restrictions = value;
        }

        public String getPublishedAt() {
            return publishedAt;
        }

        public void setPublishedAt(String value) {
            publishedAt = value;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(String value) {
            createdAt = value;
        }

        public String getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(String value) {
            updatedAt = value;
        }
    }

    public static class Student {
        private long studentId;
        private long accountId;
        private String username;
        private String indexNumber;
        private String firstName;
        private String lastName;
        private String email;
        private String phoneNumber;
        private String address;
        private String dateOfBirth;
        private boolean active;
        private boolean hasPhoto;

        public long getStudentId() { return studentId; }
        public void setStudentId(long value) { studentId = value; }
        public long getAccountId() { return accountId; }
        public void setAccountId(long value) { accountId = value; }
        public String getUsername() { return username; }
        public void setUsername(String value) { username = value; }
        public String getIndexNumber() { return indexNumber; }
        public void setIndexNumber(String value) { indexNumber = value; }
        public String getFirstName() { return firstName; }
        public void setFirstName(String value) { firstName = value; }
        public String getLastName() { return lastName; }
        public void setLastName(String value) { lastName = value; }
        public String getEmail() { return email; }
        public void setEmail(String value) { email = value; }
        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String value) { phoneNumber = value; }
        public String getAddress() { return address; }
        public void setAddress(String value) { address = value; }
        public String getDateOfBirth() { return dateOfBirth; }
        public void setDateOfBirth(String value) { dateOfBirth = value; }
        public boolean isActive() { return active; }
        public void setActive(boolean value) { active = value; }
        public boolean isHasPhoto() { return hasPhoto; }
        public void setHasPhoto(boolean value) { hasPhoto = value; }
    }

    public static class ImportResult {
        private int created;
        public int getCreated() { return created; }
        public void setCreated(int value) { created = value; }
    }
}
