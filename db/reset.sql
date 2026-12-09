-- Resets the MovieRental database to the seeded state:
-- drops all tables and the view, creates them again (db/schema.sql)
-- and inserts the demo data and accounts (db/seed.sql).
-- WARNING: all data in the database is deleted.
-- The script can be run repeatedly, on an empty or an older database.
-- Run it with sqlcmd or SSMS (it uses GO):
--   sqlcmd -S localhost -U sa -d MovieRental -i db/reset.sql

USE MovieRental;
GO

IF OBJECT_ID(N'dbo.vw_CopyAvailability', N'V') IS NOT NULL DROP VIEW dbo.vw_CopyAvailability;
IF OBJECT_ID(N'dbo.MovieGenre', N'U') IS NOT NULL DROP TABLE dbo.MovieGenre;
IF OBJECT_ID(N'dbo.MovieActor', N'U') IS NOT NULL DROP TABLE dbo.MovieActor;
IF OBJECT_ID(N'dbo.RentalItem', N'U') IS NOT NULL DROP TABLE dbo.RentalItem;
IF OBJECT_ID(N'dbo.Rental', N'U') IS NOT NULL DROP TABLE dbo.Rental;
IF OBJECT_ID(N'dbo.MovieCopy', N'U') IS NOT NULL DROP TABLE dbo.MovieCopy;
IF OBJECT_ID(N'dbo.AppUser', N'U') IS NOT NULL DROP TABLE dbo.AppUser;
IF OBJECT_ID(N'dbo.Genre', N'U') IS NOT NULL DROP TABLE dbo.Genre;
IF OBJECT_ID(N'dbo.Actor', N'U') IS NOT NULL DROP TABLE dbo.Actor;
IF OBJECT_ID(N'dbo.Movie', N'U') IS NOT NULL DROP TABLE dbo.Movie;
IF OBJECT_ID(N'dbo.Customer', N'U') IS NOT NULL DROP TABLE dbo.Customer;
IF OBJECT_ID(N'dbo.Employee', N'U') IS NOT NULL DROP TABLE dbo.Employee;
IF OBJECT_ID(N'dbo.RentalBranch', N'U') IS NOT NULL DROP TABLE dbo.RentalBranch;
GO

-- ===== Schema (same as db/schema.sql) =====
CREATE TABLE RentalBranch (
    branch_id INT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(50) NOT NULL,
    address NVARCHAR(100) NOT NULL
);

CREATE TABLE Employee (
    employee_id INT IDENTITY(1,1) PRIMARY KEY,
    branch_id INT NOT NULL,
    first_name NVARCHAR(50) NOT NULL,
    last_name NVARCHAR(50) NOT NULL,

    FOREIGN KEY (branch_id)
        REFERENCES RentalBranch(branch_id)
);

CREATE TABLE Customer (
    customer_id INT IDENTITY(1,1) PRIMARY KEY,
    first_name NVARCHAR(50) NOT NULL,
    last_name NVARCHAR(50) NOT NULL,
    phone VARCHAR(20)
);

-- Login accounts. "User" is a reserved keyword, so the table is AppUser.
-- user_role is ADMIN or USER. customer_id links a USER account to the
-- customer whose rentals it may see; employee_id links an ADMIN account to
-- the employee it works as (rentals it creates are processed by that
-- employee). An ADMIN without an employee picks one for every rental.
CREATE TABLE AppUser (
    user_id INT IDENTITY(1,1) PRIMARY KEY,
    username NVARCHAR(50) NOT NULL,
    password NVARCHAR(100) NOT NULL,
    user_role NVARCHAR(10) NOT NULL,
    customer_id INT NULL,
    employee_id INT NULL,

    CONSTRAINT UQ_AppUser_Username UNIQUE (username),

    FOREIGN KEY (customer_id)
        REFERENCES Customer(customer_id),

    CONSTRAINT FK_AppUser_Employee FOREIGN KEY (employee_id)
        REFERENCES Employee(employee_id),

    CONSTRAINT CK_AppUser_Role
        CHECK (user_role IN (N'ADMIN', N'USER')),

    CONSTRAINT CK_AppUser_Link
        CHECK ((user_role = N'USER' AND employee_id IS NULL)
            OR (user_role = N'ADMIN' AND customer_id IS NULL))
);

CREATE TABLE Movie (
    movie_id INT IDENTITY(1,1) PRIMARY KEY,
    title NVARCHAR(100) NOT NULL,
    release_year SMALLINT,
    duration_minutes SMALLINT,

    CHECK (release_year IS NULL OR release_year > 0),
    CHECK (duration_minutes IS NULL OR duration_minutes > 0)
);

CREATE TABLE Actor (
    actor_id INT IDENTITY(1,1) PRIMARY KEY,
    first_name NVARCHAR(50) NOT NULL,
    last_name NVARCHAR(50) NOT NULL
);

CREATE TABLE Genre (
    genre_id INT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(30) NOT NULL UNIQUE
);

-- POINT 3: "status" replaced by "copy_condition" (physical state only).
-- Availability is derived from open RentalItem rows (see view at the end).
CREATE TABLE MovieCopy (
    copy_id INT IDENTITY(1,1) PRIMARY KEY,
    movie_id INT NOT NULL,
    branch_id INT NOT NULL,
    format NVARCHAR(20) NOT NULL,
    copy_condition NVARCHAR(20) NOT NULL DEFAULT N'Good',

    FOREIGN KEY (movie_id)
        REFERENCES Movie(movie_id),

    FOREIGN KEY (branch_id)
        REFERENCES RentalBranch(branch_id),

    CHECK (format IN (N'DVD', N'Blu-ray', N'VHS')),
    CONSTRAINT CK_MovieCopy_Condition
        CHECK (copy_condition IN (N'Good', N'Damaged', N'Retired'))
);

CREATE TABLE Rental (
    rental_id INT IDENTITY(1,1) PRIMARY KEY,
    customer_id INT NOT NULL,
    employee_id INT NOT NULL,
    branch_id INT NOT NULL,
    rental_date DATE NOT NULL,
    status NVARCHAR(20) NOT NULL,

    FOREIGN KEY (customer_id)
        REFERENCES Customer(customer_id),

    FOREIGN KEY (employee_id)
        REFERENCES Employee(employee_id),

    FOREIGN KEY (branch_id)
        REFERENCES RentalBranch(branch_id),

    CHECK (status IN (N'Active', N'Completed', N'Cancelled'))
);

-- POINT 1: the tautological return_date CHECK has been removed.
-- Late returns are valid, so return_date is intentionally not restricted
-- against due_date.
CREATE TABLE RentalItem (
    rental_item_id INT IDENTITY(1,1) PRIMARY KEY,
    rental_id INT NOT NULL,
    copy_id INT NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE,
    price DECIMAL(6,2) NOT NULL,

    FOREIGN KEY (rental_id)
        REFERENCES Rental(rental_id),

    FOREIGN KEY (copy_id)
        REFERENCES MovieCopy(copy_id),

    UNIQUE (rental_id, copy_id),

    CHECK (price >= 0)
);

-- POINT 2: a copy can have at most one open (not yet returned) rental item.
CREATE UNIQUE INDEX UX_RentalItem_OpenCopy
ON RentalItem(copy_id)
WHERE return_date IS NULL;

CREATE TABLE MovieActor (
    movie_id INT NOT NULL,
    actor_id INT NOT NULL,

    PRIMARY KEY (movie_id, actor_id),

    FOREIGN KEY (movie_id)
        REFERENCES Movie(movie_id),

    FOREIGN KEY (actor_id)
        REFERENCES Actor(actor_id)
);

CREATE TABLE MovieGenre (
    movie_id INT NOT NULL,
    genre_id INT NOT NULL,

    PRIMARY KEY (movie_id, genre_id),

    FOREIGN KEY (movie_id)
        REFERENCES Movie(movie_id),

    FOREIGN KEY (genre_id)
        REFERENCES Genre(genre_id)
);
GO

-- POINT 3: availability derived instead of stored
CREATE VIEW vw_CopyAvailability AS
SELECT mc.copy_id,
       mc.movie_id,
       mc.branch_id,
       mc.format,
       mc.copy_condition,
       CASE
           WHEN mc.copy_condition <> N'Good' THEN N'Unavailable'
           WHEN EXISTS (SELECT 1
                        FROM RentalItem ri
                        WHERE ri.copy_id = mc.copy_id
                          AND ri.return_date IS NULL) THEN N'Rented'
           ELSE N'Available'
       END AS availability
FROM MovieCopy mc;
GO

-- ===== Demo data (same as db/seed.sql) =====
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

-- ===== Check =====
SELECT
    (SELECT COUNT(*) FROM RentalBranch) AS branches,
    (SELECT COUNT(*) FROM Employee)     AS employees,
    (SELECT COUNT(*) FROM Customer)     AS customers,
    (SELECT COUNT(*) FROM AppUser)      AS accounts,
    (SELECT COUNT(*) FROM Movie)        AS movies,
    (SELECT COUNT(*) FROM MovieCopy)    AS copies,
    (SELECT COUNT(*) FROM Rental)       AS rentals,
    (SELECT COUNT(*) FROM RentalItem)   AS rental_items;
GO

SELECT username, user_role, customer_id, employee_id
FROM AppUser
ORDER BY user_role, user_id;
GO
