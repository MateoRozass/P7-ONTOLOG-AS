@echo off
REM Arranca la plataforma (Main Container) con el RMA, el Sniffer, el vendedor y 3 compradores.
REM El Sniffer lee sniffer.properties y espia automaticamente a vendedor* y comprador*.
java -cp lib\jade.jar;out jade.Boot -gui -agents "sniffer:jade.tools.sniffer.Sniffer;vendedor:subastas.VendedorAgent;comprador1:subastas.CompradorAgent(Dune:40,Quijote:35);comprador2:subastas.CompradorAgent(Dune:30);comprador3:subastas.CompradorAgent(Quijote:50)"
