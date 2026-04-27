-- HabitFlow SQL backup
-- Generated at 2026-04-19 18:56:06

DELETE FROM aiinteraction;
DELETE FROM habit_log;
DELETE FROM note;
DELETE FROM task;
DELETE FROM habit;
DELETE FROM users;

INSERT INTO users (id, name, email, password, email_verified, active) VALUES (1, 'Admin', 'admin@habitflow.local', '$2a$10$5L3x4RizjXVHjG5.8r3saOsesHWufGXK1I9NKpf0eX0i7o90mcOha', TRUE, TRUE);
INSERT INTO users (id, name, email, password, email_verified, active) VALUES (2, 'Ananya Shetty', 'ananya.shetty@mitwpu.edu.in', NULL, TRUE, TRUE);
