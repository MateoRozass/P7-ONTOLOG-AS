#!/bin/sh
# Compila la practica. Necesita lib/jade.jar (el de la asignatura).
mkdir -p out
javac -encoding UTF-8 -cp lib/jade.jar -d out src/subastas/*.java src/subastas/ontologia/*.java src/subastas/ontologia/impl/*.java && echo "Compilado en la carpeta out"
