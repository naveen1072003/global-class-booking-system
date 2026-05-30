-- ============================================================
-- Sample Data for Learning Platform
-- All session times stored in UTC
-- Run once: mysql -u root -p learning_platform < sample-data.sql
-- Safe to re-run: INSERT IGNORE skips duplicate rows
-- ============================================================

-- Users (teachers and parents with different timezones)
INSERT IGNORE INTO users (id, name, email, role, timezone) VALUES
(1, 'Alice Johnson',  'alice@teach.com',   'TEACHER', 'America/New_York'),
(2, 'Bob Smith',      'bob@teach.com',     'TEACHER', 'Asia/Kolkata'),
(3, 'Carol White',    'carol@parent.com',  'PARENT',  'America/Los_Angeles'),
(4, 'David Brown',    'david@parent.com',  'PARENT',  'Europe/London'),
(5, 'Eva Martinez',   'eva@parent.com',    'PARENT',  'Asia/Tokyo');

-- Courses
INSERT IGNORE INTO courses (id, title, description) VALUES
(1, 'Python Coding',      'Learn Python programming from scratch'),
(2, 'Art Drawing Class',  'Fundamentals of sketching and painting'),
(3, 'Public Speaking',    'Build confidence and communication skills'),
(4, 'Minecraft Coding',   'Game-based introduction to coding'),
(5, 'Roblox Game Design', 'Design and build games in Roblox Studio');

-- Offerings (sections of courses)
INSERT IGNORE INTO offerings (id, name, course_id, teacher_id) VALUES
(1, 'Saturday Batch',        1, 1),   -- Python Coding, Alice
(2, 'Weekday Summer Camp',   2, 1),   -- Art Drawing, Alice
(3, 'Evening Batch',         3, 2),   -- Public Speaking, Bob
(4, 'Saturday Batch',        4, 2),   -- Minecraft Coding, Bob
(5, 'Weekend Warriors',      5, 1);   -- Roblox Game Design, Alice

-- Sessions
-- Offering 1: Python Coding — Saturday Batch (8 weekly sessions, Saturdays 6 PM–7 PM ET = 22:00–23:00 UTC)
INSERT IGNORE INTO sessions (id, offering_id, start_time, end_time) VALUES
(1,  1, '2025-07-05 22:00:00', '2025-07-05 23:00:00'),
(2,  1, '2025-07-12 22:00:00', '2025-07-12 23:00:00'),
(3,  1, '2025-07-19 22:00:00', '2025-07-19 23:00:00'),
(4,  1, '2025-07-26 22:00:00', '2025-07-26 23:00:00'),
(5,  1, '2025-08-02 22:00:00', '2025-08-02 23:00:00'),
(6,  1, '2025-08-09 22:00:00', '2025-08-09 23:00:00'),
(7,  1, '2025-08-16 22:00:00', '2025-08-16 23:00:00'),
(8,  1, '2025-08-23 22:00:00', '2025-08-23 23:00:00');

-- Offering 2: Art Drawing — Weekday Summer Camp (Mon–Fri, 5 PM–6 PM ET = 21:00–22:00 UTC)
INSERT IGNORE INTO sessions (id, offering_id, start_time, end_time) VALUES
(9,  2, '2025-07-07 21:00:00', '2025-07-07 22:00:00'),
(10, 2, '2025-07-08 21:00:00', '2025-07-08 22:00:00'),
(11, 2, '2025-07-09 21:00:00', '2025-07-09 22:00:00'),
(12, 2, '2025-07-10 21:00:00', '2025-07-10 22:00:00'),
(13, 2, '2025-07-11 21:00:00', '2025-07-11 22:00:00');

-- Offering 3: Public Speaking — Evening Batch (Tuesdays & Thursdays, 7 PM–8 PM IST = 13:30–14:30 UTC)
INSERT IGNORE INTO sessions (id, offering_id, start_time, end_time) VALUES
(14, 3, '2025-07-08 13:30:00', '2025-07-08 14:30:00'),
(15, 3, '2025-07-10 13:30:00', '2025-07-10 14:30:00'),
(16, 3, '2025-07-15 13:30:00', '2025-07-15 14:30:00'),
(17, 3, '2025-07-17 13:30:00', '2025-07-17 14:30:00'),
(18, 3, '2025-07-22 13:30:00', '2025-07-22 14:30:00'),
(19, 3, '2025-07-24 13:30:00', '2025-07-24 14:30:00');

-- Offering 4: Minecraft Coding — Saturday Batch (Saturdays 5 PM–6 PM IST = 11:30–12:30 UTC)
-- NOTE: intentionally overlaps with offering 5 on July 12 to demonstrate conflict detection
INSERT IGNORE INTO sessions (id, offering_id, start_time, end_time) VALUES
(20, 4, '2025-07-05 11:30:00', '2025-07-05 12:30:00'),
(21, 4, '2025-07-12 11:30:00', '2025-07-12 12:30:00'),
(22, 4, '2025-07-19 11:30:00', '2025-07-19 12:30:00'),
(23, 4, '2025-07-26 11:30:00', '2025-07-26 12:30:00');

-- Offering 5: Roblox Game Design — Weekend Warriors (Saturdays 11:45 AM–1 PM UTC — overlaps offering 4 on July 12)
INSERT IGNORE INTO sessions (id, offering_id, start_time, end_time) VALUES
(24, 5, '2025-07-05 11:45:00', '2025-07-05 13:00:00'),
(25, 5, '2025-07-12 11:45:00', '2025-07-12 13:00:00'),
(26, 5, '2025-07-19 11:45:00', '2025-07-19 13:00:00');

-- Bookings
-- Carol (LA) books Python Coding Saturday Batch
INSERT IGNORE INTO bookings (id, parent_id, offering_id) VALUES (1, 3, 1);

-- David (London) books Art Drawing Summer Camp
INSERT IGNORE INTO bookings (id, parent_id, offering_id) VALUES (2, 4, 2);

-- David (London) also books Public Speaking Evening Batch (no overlap with offering 2)
INSERT IGNORE INTO bookings (id, parent_id, offering_id) VALUES (3, 4, 3);

-- Eva (Tokyo) books Minecraft Coding Saturday Batch
-- Eva should NOT be able to book Roblox Game Design (offering 5) — sessions overlap
INSERT IGNORE INTO bookings (id, parent_id, offering_id) VALUES (4, 5, 4);
