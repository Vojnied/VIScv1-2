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
