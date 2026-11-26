@echo off
REM Arranca SOLO la plataforma: RMA + Sniffer, sin vendedor ni compradores.
REM Los agentes se crean despues desde el RMA (boton derecho en Main-Container > Start New Agent)
REM o con nuevo-comprador.bat.
java -cp lib\jade.jar;out jade.Boot -gui -agents "sniffer:jade.tools.sniffer.Sniffer"
