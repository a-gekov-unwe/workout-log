/* =====================================================================
   Workout Log - coursework, Programming Principles (UNWE)
   Database setup script for MS SQL Server

   How to run:
     1. Open SQL Server Management Studio (SSMS) and connect to your server.
     2. File -> Open -> File... -> choose this file (or New Query and paste it).
     3. Press Execute (F5).

   The script is safe to run more than once: it only creates the database
   and the table if they don't exist yet, and only adds the sample rows
   when the table is empty.
   ===================================================================== */

-- 1. Create the database
IF DB_ID(N'gymlog') IS NULL
    CREATE DATABASE gymlog;
GO

USE gymlog;
GO

-- 2. Create the table (one table is enough for the coursework)
IF OBJECT_ID(N'dbo.workouts', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.workouts (
        id            INT IDENTITY(1,1) NOT NULL,   -- generated automatically: 1, 2, 3...
        workout_date  DATE              NOT NULL,
        exercise      NVARCHAR(100)     NOT NULL,
        muscle_group  NVARCHAR(30)      NOT NULL,
        sets          INT               NOT NULL,
        reps          INT               NOT NULL,
        weight_kg     DECIMAL(6,2)      NOT NULL,   -- 0 = bodyweight exercise
        notes         NVARCHAR(200)     NULL,       -- optional

        CONSTRAINT PK_workouts        PRIMARY KEY (id),
        CONSTRAINT CK_workouts_sets   CHECK (sets BETWEEN 1 AND 50),
        CONSTRAINT CK_workouts_reps   CHECK (reps BETWEEN 1 AND 500),
        CONSTRAINT CK_workouts_weight CHECK (weight_kg BETWEEN 0 AND 1000)
    );
END
GO

-- 3. Sample data, so the application has something to show on first start
IF NOT EXISTS (SELECT 1 FROM dbo.workouts)
BEGIN
    INSERT INTO dbo.workouts (workout_date, exercise, muscle_group, sets, reps, weight_kg, notes)
    VALUES
        ('2026-11-16', N'Bench press',            N'Chest',     4,  8,  80.00, N'Last set to failure'),
        ('2026-11-16', N'Incline dumbbell press', N'Chest',     3, 10,  30.00, NULL),
        ('2026-11-16', N'Barbell row',            N'Back',      4,  8,  70.00, NULL),
        ('2026-11-17', N'Back squat',             N'Legs',      4,  6, 100.00, N'New PR'),
        ('2026-11-17', N'Romanian deadlift',      N'Legs',      3, 10,  80.00, NULL),
        ('2026-11-17', N'Hanging leg raise',      N'Core',      3, 15,   0.00, N'Bodyweight'),
        ('2026-11-19', N'Overhead press',         N'Shoulders', 4,  8,  50.00, NULL),
        ('2026-11-19', N'Pull-ups',               N'Back',      4, 10,   0.00, N'Bodyweight'),
        ('2026-11-19', N'Barbell curl',           N'Arms',      3, 12,  30.00, NULL),
        ('2026-11-19', N'Triceps pushdown',       N'Arms',      3, 12,  25.00, NULL),
        ('2026-11-20', N'Leg press',              N'Legs',      4, 12, 180.00, NULL),
        ('2026-11-20', N'Lateral raise',          N'Shoulders', 4, 15,  10.00, N'Slow negatives');
END
GO

-- 4. Check the result
SELECT * FROM dbo.workouts ORDER BY workout_date DESC, id DESC;
GO
