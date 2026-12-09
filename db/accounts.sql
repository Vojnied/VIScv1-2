-- Links admin accounts to employees and creates one demo account for every
-- customer and every employee of an EXISTING MovieRental database:
--   customer N  ->  userN  / user   (USER,  customer_id = N)
--   employee N  ->  adminN / admin  (ADMIN, employee_id = N)
-- Plain-text passwords on purpose (school project). The script can be run
-- again at any time: it only adds what is missing, e.g. accounts for
-- customers registered later. Run it with sqlcmd or SSMS (it uses GO):
--   sqlcmd -S localhost -U sa -d MovieRental -i db/accounts.sql
-- On a database older than the login table run db/auth.sql first.

IF COL_LENGTH(N'dbo.AppUser', N'employee_id') IS NULL
BEGIN
    ALTER TABLE dbo.AppUser ADD employee_id INT NULL
        CONSTRAINT FK_AppUser_Employee REFERENCES dbo.Employee(employee_id);
END
GO

IF OBJECT_ID(N'dbo.CK_AppUser_Link', N'C') IS NULL
BEGIN
    ALTER TABLE dbo.AppUser ADD CONSTRAINT CK_AppUser_Link
        CHECK ((user_role = N'USER' AND employee_id IS NULL)
            OR (user_role = N'ADMIN' AND customer_id IS NULL));
END
GO

INSERT INTO dbo.AppUser (username, password, user_role, customer_id, employee_id)
SELECT N'user' + CAST(c.customer_id AS NVARCHAR(10)), N'user', N'USER', c.customer_id, NULL
FROM dbo.Customer c
WHERE NOT EXISTS (SELECT 1 FROM dbo.AppUser u
                  WHERE u.username = N'user' + CAST(c.customer_id AS NVARCHAR(10)))
ORDER BY c.customer_id;
GO

INSERT INTO dbo.AppUser (username, password, user_role, customer_id, employee_id)
SELECT N'admin' + CAST(e.employee_id AS NVARCHAR(10)), N'admin', N'ADMIN', NULL, e.employee_id
FROM dbo.Employee e
WHERE NOT EXISTS (SELECT 1 FROM dbo.AppUser u
                  WHERE u.username = N'admin' + CAST(e.employee_id AS NVARCHAR(10)))
ORDER BY e.employee_id;
GO

SELECT u.username, u.user_role, u.customer_id, u.employee_id
FROM dbo.AppUser u
ORDER BY u.user_role, u.user_id;
GO
