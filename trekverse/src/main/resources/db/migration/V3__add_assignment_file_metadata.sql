ALTER TABLE assignments
ADD COLUMN description TEXT NULL;

ALTER TABLE assignment_submissions
ADD COLUMN file_stored_name VARCHAR(255) NULL,
ADD COLUMN file_original_name VARCHAR(255) NULL,
ADD COLUMN file_content_type VARCHAR(100) NULL,
ADD COLUMN file_size BIGINT NULL;