@echo off
if not exist out mkdir out
dir /s /B src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
echo Server running at http://localhost:8080
start http://localhost:8080
java -cp out atm.server.Main
pause