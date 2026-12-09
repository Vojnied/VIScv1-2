-- Seed data for the Movie Rental database.
-- Run schema.sql first, then this file.
-- Identity values are generated in insertion order, so the ids below are inferred:
-- RentalBranch 1-2, Employee 1-4, Customer 1-4, Movie 1-5, Actor 1-10,
-- Genre 1-6, MovieCopy 1-9, Rental 1-2, RentalItem 1-3.

INSERT INTO RentalBranch (name, address) VALUES
(N'Ostrava',  N'Masarykova 12, Ostrava'),
(N'Olomouc',  N'Horni namesti 5, Olomouc');
GO

INSERT INTO Employee (branch_id, first_name, last_name) VALUES
(1, N'Jan',    N'Novak'),
(1, N'Eva',    N'Kralova'),
(2, N'Petr',   N'Svoboda'),
(2, N'Lucie',  N'Dvorakova');
GO

INSERT INTO Customer (first_name, last_name, phone) VALUES
(N'Jan',    N'Novak',      '+420777111222'),
(N'Eva',    N'Kralova',    '+420777999000'),
(N'Petr',   N'Svoboda',    '+420777333444'),
(N'Lucie',  N'Dvorakova',  '+420777555666');
GO

-- Demo accounts (plain text on purpose, school project).
-- admin has no employee (picks one for each rental); user is linked to
-- customer 1 (Jan Novak). userN / user is the account of customer N and
-- adminN / admin the account of employee N (same rows as db/accounts.sql
-- creates on an existing database).
INSERT INTO AppUser (username, password, user_role, customer_id, employee_id) VALUES
(N'admin',  N'admin', N'ADMIN', NULL, NULL),
(N'user',   N'user',  N'USER',  1,    NULL),
(N'user1',  N'user',  N'USER',  1,    NULL),
(N'user2',  N'user',  N'USER',  2,    NULL),
(N'user3',  N'user',  N'USER',  3,    NULL),
(N'user4',  N'user',  N'USER',  4,    NULL),
(N'admin1', N'admin', N'ADMIN', NULL, 1),
(N'admin2', N'admin', N'ADMIN', NULL, 2),
(N'admin3', N'admin', N'ADMIN', NULL, 3),
(N'admin4', N'admin', N'ADMIN', NULL, 4);
GO

INSERT INTO Movie (title, release_year, duration_minutes) VALUES
(N'The Matrix',               1999, 136),
(N'Inception',                2010, 148),
(N'Pulp Fiction',             1994, 154),
(N'The Grand Budapest Hotel', 2014,  99),
(N'Alien',                    1979, 117);
GO

INSERT INTO Actor (first_name, last_name) VALUES
(N'Keanu',     N'Reeves'),
(N'Laurence',  N'Fishburne'),
(N'Leonardo',  N'DiCaprio'),
(N'Tom',       N'Hardy'),
(N'John',      N'Travolta'),
(N'Samuel',    N'Jackson'),
(N'Ralph',     N'Fiennes'),
(N'Tony',      N'Revolori'),
(N'Sigourney', N'Weaver'),
(N'Tom',       N'Skerritt');
GO

INSERT INTO Genre (name) VALUES
(N'Action'),
(N'Sci-Fi'),
(N'Drama'),
(N'Crime'),
(N'Comedy'),
(N'Thriller');
GO

-- Copy 1 is rented by rental 1 (open item). Copy 3 is Damaged, copy 6 is Retired.
INSERT INTO MovieCopy (movie_id, branch_id, format, copy_condition) VALUES
(1, 1, N'DVD',      N'Good'),
(1, 1, N'Blu-ray',  N'Good'),
(1, 2, N'DVD',      N'Damaged'),
(2, 1, N'Blu-ray',  N'Good'),
(2, 2, N'DVD',      N'Good'),
(3, 1, N'DVD',      N'Retired'),
(3, 2, N'VHS',      N'Good'),
(4, 1, N'Blu-ray',  N'Good'),
(5, 2, N'DVD',      N'Good');
GO

INSERT INTO Rental (customer_id, employee_id, branch_id, rental_date, status) VALUES
(1, 1, 1, '2026-09-01', N'Active'),
(2, 2, 1, '2026-08-10', N'Completed');
GO

INSERT INTO RentalItem (rental_id, copy_id, due_date, return_date, price) VALUES
(1, 1, '2026-09-08', NULL,         3.50),
(2, 4, '2026-08-17', '2026-08-15', 4.50),
(2, 8, '2026-08-17', '2026-08-16', 4.50);
GO

INSERT INTO MovieActor (movie_id, actor_id) VALUES
(1, 1), (1, 2),
(2, 3), (2, 4),
(3, 5), (3, 6),
(4, 7), (4, 8),
(5, 9), (5, 10);
GO

INSERT INTO MovieGenre (movie_id, genre_id) VALUES
(1, 1), (1, 2),
(2, 2), (2, 6),
(3, 3), (3, 4),
(4, 3), (4, 5),
(5, 2), (5, 6);
GO
