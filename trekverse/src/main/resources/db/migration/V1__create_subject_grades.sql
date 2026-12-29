
CREATE TABLE IF NOT EXISTS subject_grades (
    subject_grade_id BIGINT NOT NULL AUTO_INCREMENT,
    enrollment_id BIGINT NOT NULL,
    grade_letter VARCHAR(5) NOT NULL,
    grade_point DECIMAL(4,2) NOT NULL,
    backlog BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (subject_grade_id),

    CONSTRAINT uk_subject_grade_enrollment
        UNIQUE (enrollment_id),

    CONSTRAINT chk_subject_grade_point
        CHECK (grade_point >= 0 AND grade_point <= 10),

    CONSTRAINT fk_subject_grade_enrollment
        FOREIGN KEY (enrollment_id)
        REFERENCES student_enrollments(enrollment_id)
) ENGINE=InnoDB;
