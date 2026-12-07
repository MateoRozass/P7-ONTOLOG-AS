# Práctica 7: subasta inglesa de libros con JADE y ontologías

Sistema multiagente con un **vendedor** que subasta libros y varios **compradores**, siguiendo el protocolo **FIPA English Auction** (XC00031F).

## Estructura

```
src/subastas/
  Protocolo.java         constantes (protocolo, 10 s por ronda...) y uso de la ontología
  ontologia/             la ontología generada con Protégé: OntologiaSubastas + interfaces (Libro, Pujar...)
  ontologia/impl/        las clases que implementan esas interfaces (DefaultLibro, DefaultPujar...)
  VendedorAgent.java     agente vendedor: crea una SubastaBehaviour por libro
  SubastaBehaviour.java  UNA subasta de UN libro (máquina de estados)
  CompradorAgent.java    agente comprador reactivo
  VendedorGUI.java       interfaz del vendedor
  CompradorGUI.java      interfaz del comprador
sniffer.properties       el Sniffer espía solo a vendedor* y comprador*
lib/                     aquí va el jade.jar de la asignatura
protege/                 proyecto de Protégé con el diseño de la ontología (ver PROTEGE.md)
```

## Compilar y ejecutar

1. Copia el `jade.jar` de la asignatura en `lib/`.
2. Compila: `compilar.bat` (Windows) o `./compilar.sh` (Linux/Mac).
3. Ejecuta **desde la carpeta del proyecto** (ahí está `sniffer.properties`): `ejecutar.bat` o `./ejecutar.sh`.

Se abren el RMA de JADE, el Sniffer (ya espiando a los agentes), la ventana del vendedor y la de cada comprador.

Formato de los argumentos:

* Comprador: `comprador1:subastas.CompradorAgent(Dune:40,Quijote:35)` → libro:precioMáximo
* Vendedor (opcional; lo normal es usar su ventana): `vendedor:subastas.VendedorAgent(Dune:20:5)` → libro:precioSalida:incremento. Los libros pasados así salen a subasta a los 3 s.

## Abrir y cerrar agentes a mano (lo que pida el profesor)

* `plataforma.bat` / `./plataforma.sh` arranca solo el RMA y el Sniffer, sin ningún agente.
* **Crear un agente desde el RMA:** botón derecho en *Main-Container* → *Start New Agent*.
  * Vendedor: nombre `vendedor`, clase `subastas.VendedorAgent`, sin argumentos.
  * Comprador: nombre `comprador4`, clase `subastas.CompradorAgent`, argumentos `Dune:45` (o vacío, y se añaden libros desde su ventana).
* **Cerrar la ventana de un agente = matarlo** (igual que *Kill* en el RMA). Un comprador que muere se da de baja del DF y deja de recibir CFP.
* **Cerrar el RMA o el Sniffer** solo cierra esa herramienta; la plataforma sigue. Se vuelven a abrir desde el RMA (*Tools*) o relanzando. Para apagarlo todo: Ctrl+C en la terminal.
* El Sniffer espía solo a los agentes cuyo nombre empieza por `vendedor` o `comprador`. Si se crea uno con otro nombre (p. ej. `juan`), en el Sniffer: botón derecho sobre el agente → *Do sniff this agent*.

## Guion de la demostración (por apartados)

Con `ejecutar` se lanzan:

| Comprador  | Libros (máximo)          |
|------------|--------------------------|
| comprador1 | Dune (40), Quijote (35)  |
| comprador2 | Dune (30)                |
| comprador3 | Quijote (50)             |

**Apartado 1: una subasta, compradores fijos.**
En la ventana del vendedor: libro `Dune`, salida `20`, incremento `5`, pulsa **Subastar**.
Resultado esperado: rondas 20, 25 y 30 con comprador1 y comprador2. A 35 solo puja comprador1, que gana y paga **35**.

**Caso "nadie puja → gana el primero de la ronda anterior".**
Subasta `Dune` con salida `30` e incremento `15`: a 30 pujan comprador1 y comprador2; a 45 no puja nadie (los máximos son 40 y 30). Gana **el primero que pujó a 30** y paga **30**.

**Apartado 2: compradores que entran y salen.**
Durante una subasta:
* Botón **Salir de la sala** en un comprador: se da de baja del DF y deja de recibir CFP.
* Botón **Entrar en la sala**: vuelve a recibir CFP desde la siguiente ronda.
* Comprador nuevo en otro contenedor: `nuevo-comprador comprador4 Dune:45`. Entra a mitad de subasta y participa desde la siguiente ronda. El Sniffer lo espía automáticamente.
* También se puede crear un comprador desde el RMA o matarlo; al morir se da de baja del DF.

**Apartado 3: varias subastas simultáneas.**
Subasta `Dune` (20/5) y, sin esperar, `Quijote` (30/5). comprador1 participa en las dos. Cada subasta tiene su conversation-id (`vendedor-subasta-1`, `vendedor-subasta-2`) y los mensajes no se mezclan. Se puede repetir incluso con dos subastas del **mismo** libro.

**Libro que interesa antes de que exista su subasta.**
En comprador2 añade `Hobbit` con máximo 50. No pasa nada (no hay subasta). Después, en el vendedor, subasta `Hobbit`: comprador2 participa solo.

**Apartado 4: interfaces.** La tabla del vendedor muestra todas las subastas (precio, ronda, quién va ganando, pujas de la ronda, estado). La del comprador muestra sus libros de interés y el estado de cada subasta en la que participa.

## Leer el Sniffer

Cada subasta es una conversación y cada mensaje lleva el protocolo `fipa-auction-english`, el lenguaje `fipa-sl` y la ontología `OntologiaSubastas`. Haciendo doble clic en una flecha se ve el mensaje completo (conversation-id, reply-with/in-reply-to y contenido en SL, por ejemplo `((action (agent-identifier :name vendedor@...) (Ofertar :libro (Libro :titulo Dune) :precio 25)))`).

Las flechas `REQUEST`/`INFORM` con la columna **Other** son las consultas del vendedor al **DF** (páginas amarillas) para saber qué compradores hay en la sala en cada ronda.
