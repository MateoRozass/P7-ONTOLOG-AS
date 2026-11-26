#!/bin/sh
# Lanza un comprador nuevo en otro contenedor, con la plataforma ya arrancada.
# Uso:  ./nuevo-comprador.sh comprador4 Dune:45
java -cp lib/jade.jar:out jade.Boot -container -agents "$1:subastas.CompradorAgent($2)"
