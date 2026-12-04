-- =============================================================================
-- Dados de demonstração. Idempotente: pode ser corrido várias vezes.
-- Todas as contas de demo usam a password "password123" (hash BCrypt abaixo).
-- A conta de administrador é criada pelo backend no arranque (ADMIN_USERNAME /
-- ADMIN_PASSWORD) e não é tocada aqui.
-- =============================================================================

-- Cursos
INSERT INTO courses (id, name, duration, code) VALUES
	(1, 'Engenharia Informática', 3, 'LEI'),
	(2, 'Engenharia Biomédica', 3, 'LEB'),
	(3, 'Engenharia Eletrotécnica', 3, 'LEE')
ON CONFLICT DO NOTHING;

-- Unidades curriculares
INSERT INTO "course units" (id, name, semester, ects, code) VALUES
	(1, 'Algoritmos e Estruturas de Dados', 1, 6, 'AED'),
	(2, 'Matemática Discreta', 1, 6, 'MD'),
	(3, 'Sistemas Digitais', 2, 6, 'SD'),
	(4, 'Biomateriais', 2, 6, 'BIO'),
	(5, 'Circuitos Elétricos', 1, 6, 'CE')
ON CONFLICT DO NOTHING;

INSERT INTO course_uc (course_id, uc_id) VALUES
	(1, 1), (1, 2), (1, 3), (2, 4), (3, 5)
ON CONFLICT DO NOTHING;

-- Pessoas (IDs a partir de 1000 para não colidir com contas criadas pela app)
INSERT INTO people (id, name, username, type, email, curso, password) VALUES
	(1001, 'Prof. Helena Almeida',   'u200001', 'MAIN_TEACHER',       'helena.almeida@example.com',  NULL, '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1002, 'Prof. Ricardo Nunes',    'u200002', 'MAIN_TEACHER',       'ricardo.nunes@example.com',   NULL, '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1011, 'Inês Carvalho',          'u300001', 'TEACHING_ASSISTANT', 'ines.carvalho@example.com',   NULL, '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1012, 'Tiago Rocha',            'u300002', 'TEACHING_ASSISTANT', 'tiago.rocha@example.com',     NULL, '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1101, 'João Silva',             'u100001', 'STUDENT',            'joao.silva@example.com',      1,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1102, 'Maria Costa',            'u100002', 'STUDENT',            'maria.costa@example.com',     1,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1103, 'Pedro Santos',           'u100003', 'STUDENT',            'pedro.santos@example.com',    1,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1104, 'Beatriz Ferreira',       'u100004', 'STUDENT',            'beatriz.ferreira@example.com',1,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1105, 'Miguel Oliveira',        'u100005', 'STUDENT',            'miguel.oliveira@example.com', 2,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK'),
	(1106, 'Sofia Martins',          'u100006', 'STUDENT',            'sofia.martins@example.com',   3,    '$2b$10$QncfjZxbqGg8I2eYcFlZF.ZOdU6MkJwVHhjrFsPd3WCBC5OJjsgkK')
ON CONFLICT DO NOTHING;

-- Regentes e assistentes
UPDATE "course units" SET id_regente = 1001 WHERE id IN (1, 2) AND id_regente IS NULL;
UPDATE "course units" SET id_regente = 1002 WHERE id IN (3, 4, 5) AND id_regente IS NULL;

INSERT INTO "uc assistants" ("uc id", "person id") VALUES
	(1, 1011), (2, 1011), (3, 1012), (5, 1012)
ON CONFLICT DO NOTHING;

-- Inscrições
INSERT INTO person_uc (id, person_id, uc_id, status) VALUES
	(1001, 1101, 1, 'INSCRITO'), (1002, 1101, 2, 'INSCRITO'), (1003, 1101, 3, 'INSCRITO'),
	(1004, 1102, 1, 'INSCRITO'), (1005, 1102, 2, 'INSCRITO'),
	(1006, 1103, 1, 'INSCRITO'), (1007, 1103, 3, 'INSCRITO'),
	(1008, 1104, 1, 'INSCRITO'), (1009, 1104, 2, 'INSCRITO'),
	(1010, 1105, 4, 'INSCRITO'),
	(1011, 1106, 5, 'INSCRITO')
ON CONFLICT DO NOTHING;

-- Avaliações (datas relativas a hoje, para o calendário ter conteúdo)
INSERT INTO evaluations (id, uc_id, title, type, date_time, weight, notes) VALUES
	(1001, 1, 'Projeto — Grafos',      'PROJETO', date_trunc('day', now()) + interval '10 days 23 hours 59 minutes', 40, 'Entrega em grupo, relatório em PDF + código (zip).'),
	(1002, 1, 'Teste 1',               'TESTE',   date_trunc('day', now()) + interval '17 days 9 hours',  30, 'Sala GA1. Duração 1h30.'),
	(1003, 1, 'Teste 2',               'TESTE',   date_trunc('day', now()) + interval '45 days 9 hours',  30, NULL),
	(1004, 2, 'Mini-teste',            'TESTE',   date_trunc('day', now()) - interval '5 days' + interval '14 hours', 20, NULL),
	(1005, 2, 'Exame',                 'TESTE',   date_trunc('day', now()) + interval '30 days 10 hours', 80, NULL),
	(1006, 3, 'Laboratório 1',         'PROJETO', date_trunc('day', now()) + interval '7 days 23 hours 59 minutes', 50, 'Relatório individual.')
ON CONFLICT DO NOTHING;

-- Avançar as sequências do Hibernate para lá dos IDs fixos
SELECT setval('people_seq',      GREATEST((SELECT COALESCE(MAX(id), 1) FROM people),      (SELECT last_value FROM people_seq)));
SELECT setval('courses_seq',     GREATEST((SELECT COALESCE(MAX(id), 1) FROM courses),     (SELECT last_value FROM courses_seq)));
SELECT setval('"course units_seq"', GREATEST((SELECT COALESCE(MAX(id), 1) FROM "course units"), (SELECT last_value FROM "course units_seq")));
SELECT setval('person_uc_seq',   GREATEST((SELECT COALESCE(MAX(id), 1) FROM person_uc),   (SELECT last_value FROM person_uc_seq)));
SELECT setval('evaluations_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM evaluations), (SELECT last_value FROM evaluations_seq)));
