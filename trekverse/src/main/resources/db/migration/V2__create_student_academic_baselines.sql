
CREATE TABLE IF NOT EXISTS student_academic_baselines (
    baseline_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    previous_cgpa DECIMAL(4,2),
    previous_backlogs INT NOT NULL DEFAULT 0,
    academic_period VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (baseline_id),

    CONSTRAINT uk_baseline_student
        UNIQUE (student_id),

    CONSTRAINT chk_previous_cgpa
        CHECK (
            previous_cgpa IS NULL
            OR (previous_cgpa >= 0 AND previous_cgpa <= 10)
        ),

    CONSTRAINT chk_previous_backlogs
        CHECK (previous_backlogs >= 0),

    CONSTRAINT fk_baseline_student
        FOREIGN KEY (student_id)
        REFERENCES students(student_id)
) ENGINE=InnoDB;
