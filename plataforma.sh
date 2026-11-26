#!/bin/sh
# Arranca SOLO la plataforma: RMA + Sniffer, sin vendedor ni compradores.
# Los agentes se crean despues desde el RMA (boton derecho en Main-Container > Start New Agent)
# o con nuevo-comprador.sh.
java -cp lib/jade.jar:out jade.Boot -gui -agents "sniffer:jade.tools.sniffer.Sniffer"