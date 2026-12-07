# Guía: crear la ontología en Protégé y generar las clases

> **Estado: hecho.** El proyecto está en `protege/OntologiaSubastas.pprj` y el código generado en `src/subastas/ontologia/`.
> Opciones usadas en la pestaña *Ontology Bean Generator*: package `subastas.ontologia`, *location* = la carpeta `src`, opción **"J2SE and Java 1.1 compatible"**.
> El generador produjo interfaces + clases `impl/DefaultXxx` y no respetó el nombre de la ontología (`IbrowOntology`). Los dos ajustes a mano están explicados en `GUIA.md` (sección 0) y comentados en `OntologiaSubastas.java`.
> Si se vuelve a generar, hay que repetir esos dos ajustes.

El enunciado pide que la ontología se diseñe con **Protégé**. Las clases de `src/subastas/ontologia/` ya están escritas con el mismo formato que genera el **OntologyBeanGenerator (OBG)**, así que la práctica funciona desde ya. Esta guía es para crear **la misma ontología** en Protégé, generar las clases con el OBG y sustituir las que hay.

Los pasos siguen las diapositivas del profesor ("Instrucciones para el uso de Protégé y OBG"). Los nombres exactos de menús y botones pueden variar un poco: si algo no cuadra, mira también **"Ejemplo de uso de Protégé con Jade"** (partes 1 y 2) del campus virtual.

---

## 1. Instalar

1. Instala **Protégé 3.4.8** con el instalador del campus virtual (`install protege 3.4.8`).
2. Descomprime **BeanGenerator v4.1** (campus virtual) dentro de la carpeta `plugins` de Protégé.
3. Abre Protégé.

## 2. Abrir el proyecto base

En el OBG viene un proyecto de ejemplo llamado **`SimpleJADEAbstractOntology`**, en su carpeta `examples`. Ábrelo con *File → Open Project*.

Ese proyecto ya trae las clases base de JADE: **Concept**, **AgentAction** (que cuelga de Concept), **Predicate** y **AID**. No las borres: nuestras clases se crean **debajo** de ellas.

Guárdalo enseguida con otro nombre, dentro de la carpeta `protege/` de la práctica: *File → Save Project As…* → `protege/OntologiaSubastas.pprj`. Así no estropeas el ejemplo original.

## 3. Crear las clases y sus slots

Se trabaja en la pestaña **Classes**:

* Para **crear una clase**: selecciona la clase padre en el árbol de la izquierda (Concept, AgentAction o Predicate) y pulsa el botón de **crear subclase** (el icono **C** con un **+**).
* A los campos de una clase, Protégé los llama **slots**.
  * Para **crear un slot nuevo**: con la clase seleccionada, en el panel *Template Slots* pulsa **crear slot**.
  * Para **añadir un slot que ya existe** a otra clase: pulsa **añadir slot**. En Protégé los slots son comunes a todo el proyecto: `libro` y `precio` se crean una sola vez y luego se añaden al resto de clases.
* En la ventana de cada slot rellena:
  * **Name:** el nombre exacto de la tabla, respetando mayúsculas y minúsculas.
  * **Value Type:** `String`, `Integer` o `Instance`. Si es `Instance`, en *Allowed Classes* elige `Libro`.
  * **Cardinality:** marca **required**, con un único valor (*single*). Esto hace que el slot sea **obligatorio** (`MANDATORY` en el código generado).

Crea **exactamente** esto. Los nombres tienen que coincidir para que las clases generadas sustituyan a las que hay:

| Clase | Cuelga de | Slots (nombre : tipo) |
|---|---|---|
| `Libro` | **Concept** | `titulo` : String |
| `Ofertar` | **AgentAction** | `libro` : Instance de Libro · `precio` : Integer |
| `Pujar` | **AgentAction** | `libro` : Instance de Libro · `precio` : Integer |
| `Pagar` | **AgentAction** | `libro` : Instance de Libro · `precio` : Integer |
| `SubastaIniciada` | **Predicate** | `libro` : Instance de Libro · `precioSalida` : Integer · `incremento` : Integer |
| `SubastaAdjudicada` | **Predicate** | `libro` : Instance de Libro · `ganador` : String · `precio` : Integer |
| `SubastaDesierta` | **Predicate** | `libro` : Instance de Libro |
| `SubastaCancelada` | **Predicate** | `libro` : Instance de Libro |
| `PagoRealizado` | **Predicate** | `libro` : Instance de Libro · `precio` : Integer |
| `PujaAceptada` | **Predicate** | `libro` : Instance de Libro · `precio` : Integer |
| `PujaRechazada` | **Predicate** | `libro` : Instance de Libro · `precio` : Integer |

Todos los slots son **required**.

El orden de creación más cómodo:

1. `Libro` con el slot `titulo`.
2. `Pujar` con los slots `libro` y `precio`, que se crean aquí.
3. El resto de clases, **añadiendo** los slots que ya existen (`libro`, `precio`) y creando los nuevos (`precioSalida`, `incremento`, `ganador`).

Guarda el proyecto: *File → Save Project*.

## 4. Generar las clases Java con el OBG

1. Activa el plugin: *Project → Configure…* → pestaña *Tab Widgets* → marca **OntologyBeanGenerator** → OK. Aparece una pestaña nueva con ese nombre.
2. En esa pestaña rellena:
   * **Package:** `subastas.ontologia`
   * **Ontology name:** `OntologiaSubastas`
   * **Location** (carpeta de salida): una carpeta vacía cualquiera, por ejemplo `protege/generado`.
   * El resto de opciones, como vengan por defecto.
3. Pulsa el botón de **generar**.

Deberían aparecer 9 ficheros `.java`: la clase de la ontología y un bean por cada clase de la tabla.

## 5. Sustituir las clases de la práctica

1. Copia los `.java` generados a `src/subastas/ontologia/`, **reemplazando** los que hay.
2. Comprueba que la primera línea de cada fichero es `package subastas.ontologia;`.
3. Compila con `./compilar.sh` y ejecuta una subasta de prueba.

Si la **clase de la ontología** se genera con otro nombre (por ejemplo `OntologiaSubastasOntology.java` en vez de `OntologiaSubastas.java`), tienes dos opciones:

* Renombrar la clase y el fichero a `OntologiaSubastas`.
* O cambiar el nombre en los dos sitios de `Protocolo.java` donde aparece `OntologiaSubastas`.

Si sale **cualquier error de compilación**, pásaselo a Claude junto con uno de los ficheros generados: casi seguro es un nombre o un tipo distinto, y se arregla en un momento.

## 6. Qué entregar y enseñar

* La carpeta `protege/` con el proyecto (`.pprj`, `.pont`, `.pins`). Es el diseño de la ontología que pide el enunciado.
* En la defensa, abre el proyecto en Protégé y enseña el árbol de clases: Concept → Libro, AgentAction → Ofertar, Pujar y Pagar, Predicate → los siete predicados. Después enseña el Sniffer con los mensajes en SL.
