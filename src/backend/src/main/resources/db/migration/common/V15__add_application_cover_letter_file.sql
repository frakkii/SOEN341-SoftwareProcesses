ALTER TABLE application ADD COLUMN cover_letter_file_name VARCHAR(255);
ALTER TABLE application ADD COLUMN cover_letter_content_type VARCHAR(255);
ALTER TABLE application ADD COLUMN cover_letter_data BYTEA;
