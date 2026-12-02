-- =============================================================================
-- TAO TAI KHOAN SQL LOGIN RIENG CHO UNG DUNG JAVA (2A - V-Style Shop)
-- Chay script nay 1 lan bang SSMS/SQLCMD voi quyen Windows Auth (-E) hoac sa
-- =============================================================================

USE [master];
GO

IF SUSER_ID(N'vstyle_app') IS NULL
BEGIN
    CREATE LOGIN [vstyle_app]
    WITH PASSWORD = N'VStyle@2026',
         DEFAULT_DATABASE = [VStyleShop],
         CHECK_EXPIRATION = OFF,
         CHECK_POLICY = OFF;
END
GO

IF DB_ID(N'VStyleShop') IS NOT NULL
BEGIN
    ALTER DATABASE [VStyleShop] SET AUTO_CLOSE OFF;
    EXEC(N'
        USE [VStyleShop];
        IF USER_ID(N''vstyle_app'') IS NULL
            CREATE USER [vstyle_app] FOR LOGIN [vstyle_app];
        ALTER ROLE [db_datareader] ADD MEMBER [vstyle_app];
        ALTER ROLE [db_datawriter] ADD MEMBER [vstyle_app];
    ');
END
GO

IF DB_ID(N'VStyleShopTest') IS NOT NULL
BEGIN
    ALTER DATABASE [VStyleShopTest] SET AUTO_CLOSE OFF;
    EXEC(N'
        USE [VStyleShopTest];
        IF USER_ID(N''vstyle_app'') IS NULL
            CREATE USER [vstyle_app] FOR LOGIN [vstyle_app];
        ALTER ROLE [db_owner] ADD MEMBER [vstyle_app];
    ');
END
GO
