@echo off
chcp 65001 > nul
cd /d "%~dp0"
title V-Style Shop - Storefront & Sales (A3 / A4)
dir /b "target\dependency\*.jar" >nul 2>&1 || (
    call mvn -q dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
)
call mvn -q compile
if errorlevel 1 (
    echo Loi bien dich du an Java!
    pause
    exit /b 1
)
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "target\classes;target\dependency\*" com.vstyleshop.ui.ShopMain
pause
