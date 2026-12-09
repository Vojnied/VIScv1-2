-- Adds the login table and the two demo accounts to an existing MovieRental
-- database without touching the movie/rental data. Run once with sqlcmd or SSMS:
--   sqlcmd -S localhost -U sa -d MovieRental -i db/auth.sql

IF OBJECT_ID(N'dbo.AppUser', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.AppUser (
        user_id INT IDENTITY(1,1) PRIMARY KEY,
        username NVARCHAR(50) NOT NULL,
        password NVARCHAR(100) NOT NULL,
        user_role NVARCHAR(10) NOT NULL,
        customer_id INT NULL,

        CONSTRAINT UQ_AppUser_Username UNIQUE (username),

        FOREIGN KEY (customer_id)
            REFERENCES dbo.Customer(customer_id),

        CONSTRAINT CK_AppUser_Role
            CHECK (user_role IN (N'ADMIN', N'USER'))
    );
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.AppUser WHERE username = N'admin')
BEGIN
    INSERT INTO dbo.AppUser (username, password, user_role, customer_id)
    VALUES (N'admin', N'admin', N'ADMIN', NULL);
END
GO

-- The demo user is linked to the first existing customer so it has rentals
-- to show. If the Customer table is empty, the account is skipped; register
-- a user from the application instead.
IF NOT EXISTS (SELECT 1 FROM dbo.AppUser WHERE username = N'user')
BEGIN
    INSERT INTO dbo.AppUser (username, password, user_role, customer_id)
    SELECT N'user', N'user', N'USER', c.customer_id
    FROM (SELECT TOP 1 customer_id FROM dbo.Customer ORDER BY customer_id) c;
END
GO
