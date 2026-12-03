-- Fikcionalni podaci za lokalnu demonstraciju; prije toga uključiti postojeći demo seed naloga.
-- Ponovno izvršavanje ne prepisuje postojeće podatke ni odluke.
START TRANSACTION;

SET @student_id = (SELECT s.student_id FROM student s JOIN account a ON a.account_id = s.account_id
                   WHERE a.username = 'student' AND a.role = 'STUDENT');
SET @company_id = (SELECT c.company_id FROM company c JOIN account a ON a.account_id = c.account_id
                   WHERE a.username = 'kompanija' AND a.role = 'COMPANY');

INSERT INTO student_skill (student_id, skill_name, proficiency_level)
SELECT @student_id, 'Java', 'Srednji' WHERE @student_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM student_skill WHERE student_id = @student_id AND skill_name = 'Java');
INSERT INTO student_interest (student_id, interest_name)
SELECT @student_id, 'Razvoj web aplikacija' WHERE @student_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM student_interest WHERE student_id = @student_id AND interest_name = 'Razvoj web aplikacija');

INSERT INTO internship (company_id, title, description, period_start_date, period_end_date,
                        application_deadline, requirements, restrictions, status, published_at, created_at, updated_at)
SELECT @company_id, '[DEMO] Razvoj web aplikacije', 'Fikcionalna praksa: razvoj male web aplikacije uz mentora.',
       DATE_ADD(CURRENT_DATE(), INTERVAL 30 DAY), DATE_ADD(CURRENT_DATE(), INTERVAL 90 DAY),
       DATE_ADD(CURRENT_DATE(), INTERVAL 20 DAY), 'Osnove Jave i SQL-a.', NULL,
       'PUBLISHED', UTC_TIMESTAMP(), UTC_TIMESTAMP(), UTC_TIMESTAMP()
WHERE @company_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM internship WHERE company_id = @company_id AND title = '[DEMO] Razvoj web aplikacije');

INSERT INTO internship (company_id, title, description, period_start_date, period_end_date,
                        application_deadline, requirements, restrictions, status, published_at, created_at, updated_at)
SELECT @company_id, '[DEMO] Završena praksa', 'Fikcionalna završena praksa za pregled dnevnika i procjena.',
       DATE_SUB(CURRENT_DATE(), INTERVAL 70 DAY), DATE_SUB(CURRENT_DATE(), INTERVAL 14 DAY),
       DATE_SUB(CURRENT_DATE(), INTERVAL 80 DAY), 'Osnove razvoja softvera.', NULL,
       'CLOSED', UTC_TIMESTAMP(), UTC_TIMESTAMP(), UTC_TIMESTAMP()
WHERE @company_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM internship WHERE company_id = @company_id AND title = '[DEMO] Završena praksa');

SET @current_id = (SELECT internship_id FROM internship WHERE company_id = @company_id
                   AND title = '[DEMO] Razvoj web aplikacije' ORDER BY internship_id LIMIT 1);
SET @completed_id = (SELECT internship_id FROM internship WHERE company_id = @company_id
                     AND title = '[DEMO] Završena praksa' ORDER BY internship_id LIMIT 1);
SET @java_id = (SELECT technology_id FROM technology WHERE technology_name = 'Java');
INSERT IGNORE INTO internship_technology (internship_id, technology_id)
SELECT @current_id, @java_id WHERE @current_id IS NOT NULL AND @java_id IS NOT NULL;
INSERT IGNORE INTO internship_technology (internship_id, technology_id)
SELECT @completed_id, @java_id WHERE @completed_id IS NOT NULL AND @java_id IS NOT NULL;

INSERT INTO internship_application (internship_id, student_id, status, applied_at, decision_at)
SELECT @completed_id, @student_id, 'ACCEPTED', UTC_TIMESTAMP(), UTC_TIMESTAMP()
WHERE @completed_id IS NOT NULL AND @student_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM internship_application WHERE internship_id = @completed_id AND student_id = @student_id);
SET @application_id = (SELECT internship_application_id FROM internship_application
                       WHERE internship_id = @completed_id AND student_id = @student_id AND status = 'ACCEPTED');
INSERT INTO placement (internship_application_id, created_at)
SELECT @application_id, UTC_TIMESTAMP() WHERE @application_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM placement WHERE internship_application_id = @application_id);
SET @placement_id = (SELECT placement_id FROM placement WHERE internship_application_id = @application_id);

INSERT INTO weekly_log (placement_id, week_start_date, activities, learnings, obstacles, created_at, updated_at)
SELECT @placement_id, DATE_SUB(i.period_start_date, INTERVAL WEEKDAY(i.period_start_date) DAY),
       'Upoznavanje sa zadatkom i priprema razvojnog okruženja.', 'Osnove rada u timu.', NULL,
       UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM internship i WHERE i.internship_id = @completed_id AND @placement_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM weekly_log WHERE placement_id = @placement_id);
INSERT INTO company_evaluation (placement_id, grade, comment, created_at, updated_at)
SELECT @placement_id, 4, 'Fikcionalna povratna informacija: student je savjesno izvršavao zadatke.', UTC_TIMESTAMP(), UTC_TIMESTAMP()
WHERE @placement_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM company_evaluation WHERE placement_id = @placement_id);
INSERT INTO faculty_evaluation (placement_id, grade, comment, created_at, updated_at)
SELECT @placement_id, 9, 'Fikcionalna ocjena za demonstraciju.', UTC_TIMESTAMP(), UTC_TIMESTAMP()
WHERE @placement_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM faculty_evaluation WHERE placement_id = @placement_id);

COMMIT;
