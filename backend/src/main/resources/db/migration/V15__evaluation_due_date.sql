-- The deadline the Company Secretary sets for respondents to submit by, separate from close_date
-- (the date the evaluation was actually closed).
ALTER TABLE evaluations ADD COLUMN due_date DATE;
