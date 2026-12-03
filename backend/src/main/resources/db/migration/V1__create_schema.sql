CREATE TABLE `account` (
    account_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('STUDENT', 'FACULTY', 'COMPANY') NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    CONSTRAINT pk_account PRIMARY KEY (account_id),
    CONSTRAINT uq_account_username UNIQUE (username),
    CONSTRAINT ck_account_username_not_blank CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CONSTRAINT ck_account_password_hash_not_blank CHECK (CHAR_LENGTH(TRIM(password_hash)) > 0),
    CONSTRAINT ck_account_is_active CHECK (is_active IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE company (
    company_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    account_id BIGINT UNSIGNED NOT NULL,
    company_name VARCHAR(200) NOT NULL,
    CONSTRAINT pk_company PRIMARY KEY (company_id),
    CONSTRAINT uq_company_account UNIQUE (account_id),
    CONSTRAINT ck_company_name_not_blank CHECK (CHAR_LENGTH(TRIM(company_name)) > 0),
    CONSTRAINT fk_company_account
        FOREIGN KEY (account_id) REFERENCES `account` (account_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE student (
    student_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    account_id BIGINT UNSIGNED NOT NULL,
    index_number VARCHAR(30) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone_number VARCHAR(50) NULL,
    address VARCHAR(300) NULL,
    date_of_birth DATE NULL,
    photo_path VARCHAR(500) NULL,
    CONSTRAINT pk_student PRIMARY KEY (student_id),
    CONSTRAINT uq_student_account UNIQUE (account_id),
    CONSTRAINT uq_student_index_number UNIQUE (index_number),
    CONSTRAINT uq_student_email UNIQUE (email),
    CONSTRAINT ck_student_index_number_not_blank CHECK (CHAR_LENGTH(TRIM(index_number)) > 0),
    CONSTRAINT ck_student_first_name_not_blank CHECK (CHAR_LENGTH(TRIM(first_name)) > 0),
    CONSTRAINT ck_student_last_name_not_blank CHECK (CHAR_LENGTH(TRIM(last_name)) > 0),
    CONSTRAINT ck_student_email_not_blank CHECK (CHAR_LENGTH(TRIM(email)) > 0),
    CONSTRAINT ck_student_photo_path_not_blank CHECK (photo_path IS NULL OR CHAR_LENGTH(TRIM(photo_path)) > 0),
    CONSTRAINT fk_student_account
        FOREIGN KEY (account_id) REFERENCES `account` (account_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE student_qualification (
    student_qualification_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    qualification_type ENUM('EDUCATION', 'TRAINING') NOT NULL,
    institution_name VARCHAR(200) NOT NULL,
    title VARCHAR(200) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    description TEXT NULL,
    CONSTRAINT pk_student_qualification PRIMARY KEY (student_qualification_id),
    CONSTRAINT ck_student_qualification_institution_not_blank CHECK (CHAR_LENGTH(TRIM(institution_name)) > 0),
    CONSTRAINT ck_student_qualification_title_not_blank CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT ck_student_qualification_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_student_qualification_description_not_blank CHECK (description IS NULL OR CHAR_LENGTH(TRIM(description)) > 0),
    CONSTRAINT fk_student_qualification_student
        FOREIGN KEY (student_id) REFERENCES student (student_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE student_experience (
    student_experience_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    experience_type ENUM('WORK', 'INTERNSHIP') NOT NULL,
    organization_name VARCHAR(200) NOT NULL,
    position_title VARCHAR(200) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    description TEXT NULL,
    CONSTRAINT pk_student_experience PRIMARY KEY (student_experience_id),
    CONSTRAINT ck_student_experience_organization_not_blank CHECK (CHAR_LENGTH(TRIM(organization_name)) > 0),
    CONSTRAINT ck_student_experience_position_not_blank CHECK (CHAR_LENGTH(TRIM(position_title)) > 0),
    CONSTRAINT ck_student_experience_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_student_experience_description_not_blank CHECK (description IS NULL OR CHAR_LENGTH(TRIM(description)) > 0),
    CONSTRAINT fk_student_experience_student
        FOREIGN KEY (student_id) REFERENCES student (student_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE student_skill (
    student_skill_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    skill_name VARCHAR(150) NOT NULL,
    proficiency_level VARCHAR(50) NULL,
    CONSTRAINT pk_student_skill PRIMARY KEY (student_skill_id),
    CONSTRAINT uq_student_skill_name UNIQUE (student_id, skill_name),
    CONSTRAINT ck_student_skill_name_not_blank CHECK (CHAR_LENGTH(TRIM(skill_name)) > 0),
    CONSTRAINT ck_student_skill_level_not_blank CHECK (proficiency_level IS NULL OR CHAR_LENGTH(TRIM(proficiency_level)) > 0),
    CONSTRAINT fk_student_skill_student
        FOREIGN KEY (student_id) REFERENCES student (student_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE student_interest (
    student_interest_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    interest_name VARCHAR(150) NOT NULL,
    CONSTRAINT pk_student_interest PRIMARY KEY (student_interest_id),
    CONSTRAINT uq_student_interest_name UNIQUE (student_id, interest_name),
    CONSTRAINT ck_student_interest_name_not_blank CHECK (CHAR_LENGTH(TRIM(interest_name)) > 0),
    CONSTRAINT fk_student_interest_student
        FOREIGN KEY (student_id) REFERENCES student (student_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE technology (
    technology_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    technology_name VARCHAR(100) NOT NULL,
    CONSTRAINT pk_technology PRIMARY KEY (technology_id),
    CONSTRAINT uq_technology_name UNIQUE (technology_name),
    CONSTRAINT ck_technology_name_not_blank CHECK (CHAR_LENGTH(TRIM(technology_name)) > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE internship (
    internship_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    company_id BIGINT UNSIGNED NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    period_start_date DATE NOT NULL,
    period_end_date DATE NOT NULL,
    application_deadline DATE NOT NULL,
    requirements TEXT NULL,
    restrictions TEXT NULL,
    status ENUM('DRAFT', 'PUBLISHED', 'CLOSED') NOT NULL DEFAULT 'DRAFT',
    published_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT pk_internship PRIMARY KEY (internship_id),
    CONSTRAINT ck_internship_title_not_blank CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT ck_internship_description_not_blank CHECK (CHAR_LENGTH(TRIM(description)) > 0),
    CONSTRAINT ck_internship_period CHECK (period_end_date >= period_start_date),
    CONSTRAINT ck_internship_deadline CHECK (application_deadline <= period_start_date),
    CONSTRAINT ck_internship_requirements_not_blank CHECK (requirements IS NULL OR CHAR_LENGTH(TRIM(requirements)) > 0),
    CONSTRAINT ck_internship_restrictions_not_blank CHECK (restrictions IS NULL OR CHAR_LENGTH(TRIM(restrictions)) > 0),
    CONSTRAINT ck_internship_published_at CHECK (
        (status = 'DRAFT' AND published_at IS NULL)
        OR (status IN ('PUBLISHED', 'CLOSED') AND published_at IS NOT NULL)
    ),
    CONSTRAINT fk_internship_company
        FOREIGN KEY (company_id) REFERENCES company (company_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    INDEX idx_internship_company_status (company_id, status),
    INDEX idx_internship_status_deadline (status, application_deadline)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE internship_technology (
    internship_id BIGINT UNSIGNED NOT NULL,
    technology_id BIGINT UNSIGNED NOT NULL,
    CONSTRAINT pk_internship_technology PRIMARY KEY (internship_id, technology_id),
    CONSTRAINT fk_internship_technology_internship
        FOREIGN KEY (internship_id) REFERENCES internship (internship_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_internship_technology_technology
        FOREIGN KEY (technology_id) REFERENCES technology (technology_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    INDEX idx_internship_technology_technology (technology_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE internship_application (
    internship_application_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    internship_id BIGINT UNSIGNED NOT NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    applied_at DATETIME NOT NULL,
    decision_at DATETIME NULL,
    CONSTRAINT pk_internship_application PRIMARY KEY (internship_application_id),
    CONSTRAINT uq_internship_application_student UNIQUE (internship_id, student_id),
    CONSTRAINT ck_internship_application_decision CHECK (
        (status = 'PENDING' AND decision_at IS NULL)
        OR (status IN ('ACCEPTED', 'REJECTED') AND decision_at IS NOT NULL)
    ),
    CONSTRAINT ck_internship_application_decision_after_application CHECK (
        decision_at IS NULL OR decision_at >= applied_at
    ),
    CONSTRAINT fk_internship_application_internship
        FOREIGN KEY (internship_id) REFERENCES internship (internship_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_internship_application_student
        FOREIGN KEY (student_id) REFERENCES student (student_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    INDEX idx_internship_application_student_status (student_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE placement (
    placement_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    internship_application_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT pk_placement PRIMARY KEY (placement_id),
    CONSTRAINT uq_placement_application UNIQUE (internship_application_id),
    CONSTRAINT fk_placement_application
        FOREIGN KEY (internship_application_id) REFERENCES internship_application (internship_application_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE weekly_log (
    weekly_log_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    placement_id BIGINT UNSIGNED NOT NULL,
    week_start_date DATE NOT NULL,
    activities TEXT NOT NULL,
    learnings TEXT NULL,
    obstacles TEXT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT pk_weekly_log PRIMARY KEY (weekly_log_id),
    CONSTRAINT uq_weekly_log_placement_week UNIQUE (placement_id, week_start_date),
    CONSTRAINT ck_weekly_log_activities_not_blank CHECK (CHAR_LENGTH(TRIM(activities)) > 0),
    CONSTRAINT ck_weekly_log_learnings_not_blank CHECK (learnings IS NULL OR CHAR_LENGTH(TRIM(learnings)) > 0),
    CONSTRAINT ck_weekly_log_obstacles_not_blank CHECK (obstacles IS NULL OR CHAR_LENGTH(TRIM(obstacles)) > 0),
    CONSTRAINT fk_weekly_log_placement
        FOREIGN KEY (placement_id) REFERENCES placement (placement_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE company_evaluation (
    company_evaluation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    placement_id BIGINT UNSIGNED NOT NULL,
    grade TINYINT UNSIGNED NOT NULL,
    comment TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT pk_company_evaluation PRIMARY KEY (company_evaluation_id),
    CONSTRAINT uq_company_evaluation_placement UNIQUE (placement_id),
    CONSTRAINT ck_company_evaluation_grade CHECK (grade BETWEEN 1 AND 5),
    CONSTRAINT ck_company_evaluation_comment_not_blank CHECK (CHAR_LENGTH(TRIM(comment)) > 0),
    CONSTRAINT fk_company_evaluation_placement
        FOREIGN KEY (placement_id) REFERENCES placement (placement_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE faculty_evaluation (
    faculty_evaluation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    placement_id BIGINT UNSIGNED NOT NULL,
    grade TINYINT UNSIGNED NOT NULL,
    comment TEXT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT pk_faculty_evaluation PRIMARY KEY (faculty_evaluation_id),
    CONSTRAINT uq_faculty_evaluation_placement UNIQUE (placement_id),
    CONSTRAINT ck_faculty_evaluation_grade CHECK (grade BETWEEN 5 AND 10),
    CONSTRAINT ck_faculty_evaluation_comment_not_blank CHECK (comment IS NULL OR CHAR_LENGTH(TRIM(comment)) > 0),
    CONSTRAINT fk_faculty_evaluation_placement
        FOREIGN KEY (placement_id) REFERENCES placement (placement_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
