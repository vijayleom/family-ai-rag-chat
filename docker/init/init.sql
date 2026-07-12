-- Create sample employees table and seed data for the demo
/*CREATE TABLE IF NOT EXISTS employees (
  id SERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  rank VARCHAR(50),
  department VARCHAR(100),
  salary NUMERIC(12,2),
  hire_date DATE
);

TRUNCATE TABLE employees;

INSERT INTO employees (name, rank, department, salary, hire_date) VALUES
('Alice Johnson','Officer','Operations',75000,'2019-03-15'),
('Bob Smith','Manager','Engineering',120000,'2017-07-01'),
('Carol White','Officer','Security',68000,'2020-11-20'),
('David Brown','Engineer','Engineering',95000,'2018-01-05'),
('Eve Davis','Officer','Operations',70000,'2021-05-30'),
('Frank Moore','Analyst','Finance',65000,'2019-09-10'),
('Grace Lee','Officer','Finance',72000,'2022-02-14'),
('Hank Green','Manager','Sales',110000,'2016-10-03'),
('Ivy King','Associate','Sales',54000,'2023-01-12'),
('Jack Hill','Officer','Engineering',80000,'2015-12-01');*/

-- Add an index on lower(rank) for faster rank lookups

-- Create People Table
CREATE TABLE IF NOT EXISTS people (
    person_id SERIAL PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    gender VARCHAR(20) DEFAULT 'Unknown',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create Relationship Types Enum
-- Create Relationships Table (Handles Marriages and Parentage)
CREATE TABLE IF NOT EXISTS relationships (
    relationship_id SERIAL PRIMARY KEY,
    person_id_1 INT REFERENCES people(person_id) ON DELETE CASCADE,
    person_id_2 INT REFERENCES people(person_id) ON DELETE CASCADE,
    relationship_type VARCHAR(20) NOT NULL,
    CONSTRAINT unique_relationship UNIQUE (person_id_1, person_id_2, relationship_type),
    CONSTRAINT self_relationship_check CHECK (person_id_1 <> person_id_2)
);

-- Indexes for performance on large family trees
CREATE INDEX IF NOT EXISTS idx_people_name ON people(full_name);
CREATE INDEX IF NOT EXISTS idx_rel_lookup ON relationships(person_id_1, relationship_type);

-- Clear existing family demo data so the script can be rerun safely.
TRUNCATE TABLE relationships, people RESTART IDENTITY CASCADE;

-- ============================================================================
-- INSERT PEOPLE (Pink = Female, Blue = Male)
-- ============================================================================
INSERT INTO people (person_id, full_name, gender) VALUES
-- Generation 1 (Top Ancestors)
(1, 'Lourdu Mary', 'Female'), (2, 'Gnanaprakasam Pillai', 'Male'),

-- Generation 2
(3, 'Anna Manickam', 'Female'), (4, 'Amalorpavam Mary', 'Female'), 
(5, 'Joseph Pillai', 'Male'), (6, 'Pitchai', 'Male'), 
(7, 'Santhanasamy', 'Male'), (8, 'Philominal Mary', 'Female'),

-- Generation 3 (Couples & Siblings)
(9, 'Fatima Rosary', 'Female'), (10, 'Sundararaj', 'Male'),
(11, 'Ludos Benencia Therese', 'Female'), (12, 'Marcelin', 'Male'),
(13, 'Sucilla', 'Female'), (14, 'John Britto', 'Male'),
(15, 'Adaikkala Mary Henrietta', 'Female'), (16, 'Joseph (Tirunelveli)', 'Male'),
(17, 'Gracy', 'Female'), (18, 'Felix Raj', 'Male'),
(19, 'Wiseline Rani', 'Female'), (20, 'T.M.J. Edward', 'Male'),
(21, 'Paul Raj', 'Male'),

-- Generation 4
(22, 'Jency Pricilla', 'Female'), (23, 'Antonyraj Bharathkumar', 'Male'),
(24, 'Lavanya', 'Female'), (25, 'Jennifer Anand', 'Male'),
(26, 'Ajeena Merin', 'Female'), (27, 'Vijay Leo', 'Male'),
(28, 'Monica', 'Female'), (29, 'Manoj', 'Male'),
(30, 'Nina', 'Female'), (31, 'Nirmal', 'Male'),
(32, 'Jega', 'Male'), (33, 'Adelind', 'Female'),
(34, 'James', 'Male'), (35, 'Thenmozhi', 'Female'),
(36, 'Leo Kingston', 'Male'), (37, 'Divya', 'Female'),
(38, 'Christopher', 'Male'), (39, 'Martin', 'Male'),
(40, 'Jennifer Mary', 'Female'),

-- Generation 5 (Bottom Row)
(41, 'Betsy', 'Female'), (42, 'Stacy', 'Female'),
(43, 'Evelyn Chara', 'Female'), (44, 'Mireya Jo', 'Female'),
(45, 'Jayden', 'Male'), (46, 'Althea', 'Female'),
(47, 'Shane Austin', 'Male'), (48, 'Kevin', 'Male'),
(49, 'Sherlin', 'Female'), (50, 'Rishona', 'Female'),
(51, 'Cruzina', 'Female'), (52, 'Staffan', 'Male'),
(53, 'Brayden', 'Male');

-- Adjust Serial Sequence after manual ID insertion
SELECT setval('people_person_id_seq', COALESCE((SELECT MAX(person_id)+1 FROM people), 1), false);


-- ============================================================================
-- INSERT RELATIONSHIPS
-- ============================================================================
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (1,2,'Spouse'),
	 (4,5,'Spouse'),
	 (9,10,'Spouse'),
	 (11,12,'Spouse'),
	 (13,14,'Spouse'),
	 (15,16,'Spouse'),
	 (17,18,'Spouse'),
	 (19,20,'Spouse'),
	 (22,23,'Spouse'),
	 (24,25,'Spouse');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (26,27,'Spouse'),
	 (28,29,'Spouse'),
	 (30,31,'Spouse'),
	 (34,35,'Spouse'),
	 (37,38,'Spouse'),
	 (39,40,'Spouse'),
	 (1,3,'Parent'),
	 (2,3,'Parent'),
	 (1,4,'Parent'),
	 (2,4,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (1,6,'Parent'),
	 (2,6,'Parent'),
	 (1,7,'Parent'),
	 (2,7,'Parent'),
	 (1,8,'Parent'),
	 (2,8,'Parent'),
	 (5,9,'Parent'),
	 (4,11,'Parent'),
	 (5,11,'Parent'),
	 (4,14,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (5,14,'Parent'),
	 (4,15,'Parent'),
	 (5,15,'Parent'),
	 (4,18,'Parent'),
	 (5,18,'Parent'),
	 (4,19,'Parent'),
	 (5,19,'Parent'),
	 (4,21,'Parent'),
	 (5,21,'Parent'),
	 (4,9,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (9,22,'Parent'),
	 (10,22,'Parent'),
	 (10,25,'Parent'),
	 (9,25,'Parent'),
	 (11,27,'Parent'),
	 (12,27,'Parent'),
	 (12,29,'Parent'),
	 (11,29,'Parent'),
	 (13,31,'Parent'),
	 (14,31,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (13,32,'Parent'),
	 (14,32,'Parent'),
	 (15,34,'Parent'),
	 (16,34,'Parent'),
	 (15,36,'Parent'),
	 (16,36,'Parent'),
	 (17,37,'Parent'),
	 (18,37,'Parent'),
	 (19,39,'Parent'),
	 (20,39,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (22,41,'Parent'),
	 (23,41,'Parent'),
	 (22,42,'Parent'),
     (23,42,'Parent'),
	 (28,46,'Parent'),
	 (29,46,'Parent'),
	 (24,43,'Parent'),
	 (25,43,'Parent'),
	 (26,44,'Parent'),
	 (27,44,'Parent'),
	 (26,45,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (27,45,'Parent'),
	 (30,47,'Parent'),
	 (31,47,'Parent'),
	 (33,48,'Parent'),
	 (34,48,'Parent'),
	 (33,49,'Parent'),
	 (34,49,'Parent'),
	 (35,50,'Parent'),
	 (36,50,'Parent'),
	 (35,51,'Parent');
INSERT INTO public.relationships (person_id_1,person_id_2,relationship_type) VALUES
	 (36,51,'Parent'),
	 (37,52,'Parent'),
	 (38,52,'Parent'),
	 (39,53,'Parent'),
	 (40,53,'Parent');
