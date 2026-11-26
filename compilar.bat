@echo off
REM Compila la practica. Necesita lib\jade.jar (el de la asignatura).
if not exist out mkdir out
javac -encoding UTF-8 -cp lib\jade.jar -d out src\subastas\*.java src\subastas\ontologia\*.java src\subastas\ontologia\impl\*.java
echo Compilado en la carpeta out
