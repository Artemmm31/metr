@echo off
javac src\HalsteadParser.java
if %errorlevel% == 0 (
    java -cp src HalsteadParser
)
pause