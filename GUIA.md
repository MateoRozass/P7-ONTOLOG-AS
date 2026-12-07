# Guía para entender y defender la práctica 7

La práctica 7 es **la práctica 6 con una ontología para el contenido de los mensajes**. Los agentes, las rondas, el protocolo FIPA English Auction, el DF, las ventanas... todo funciona igual. Lo único que cambia es **qué va dentro de cada mensaje**:

| | Práctica 6 | Práctica 7 |
|---|---|---|
| Contenido de un CFP | `cfp;libro=Dune;precio=25;ronda=2` (texto inventado por nosotros) | Objeto `Ofertar(libro=Libro(Dune), precio=25)` de la ontología |
| Cómo se escribe | Concatenando texto | `fillContent()` (objeto Java → texto SL) |
| Cómo se lee | `tipo()` y `campo()` troceando el texto | `extractContent()` (texto SL → objeto Java) |
| Si el contenido está mal | No se detecta hasta que algo falla | JADE da error y se responde `NOT_UNDERSTOOD` |

## 0. La ontología

Una ontología es el **vocabulario común** que comparten el vendedor y los compradores: qué "cosas" existen, qué campos tienen y de qué tipo son. Se diseña en **Protégé** y el plugin **OntologyBeanGenerator** genera las clases Java (ver `PROTEGE.md`). Están en el paquete `subastas.ontologia`.

| Elemento | Tipo | Campos | Por qué ese tipo |
|---|---|---|---|
| `Libro` | **Concept** | `titulo` (String) | Es una **cosa** que existe |
| `Ofertar` | **AgentAction** | `libro` (Libro), `precio` (int) | Lo **hace** el vendedor en el CFP: ofrecer el libro a un precio |
| `Pujar` | **AgentAction** | `libro` (Libro), `precio` (int) | Lo **hace** el comprador en el PROPOSE: pujar por el libro a ese precio |
| `Pagar` | **AgentAction** | `libro` (Libro), `precio` (int) | Es algo que se **hace**: pagar el libro ganado |
| `SubastaIniciada` | **Predicate** | `libro`, `precioSalida` (int), `incremento` (int) | Es un **hecho**: "la subasta de Dune ha empezado a 20" |
| `SubastaAdjudicada` | **Predicate** | `libro`, `ganador` (String), `precio` (int) | Hecho: "Dune se ha adjudicado a comprador1 por 35" |
| `SubastaDesierta` | **Predicate** | `libro` | Hecho: "la subasta de Dune ha quedado desierta" |
| `SubastaCancelada` | **Predicate** | `libro` | Hecho: "la subasta de Dune se ha cancelado" |
| `PagoRealizado` | **Predicate** | `libro`, `precio` (int) | Hecho: "he pagado 35 por Dune" |
| `PujaAceptada` | **Predicate** | `libro`, `precio` (int) | Hecho: "tu puja de 25 por Dune es la que vale" (ACCEPT) |
| `PujaRechazada` | **Predicate** | `libro`, `precio` (int) | Hecho: "tu puja de 25 por Dune no cuenta" (REJECT) |

La regla para elegir:

* **INFORM, ACCEPT y REJECT** cuentan un hecho → su contenido es un **Predicate**.
* **CFP, PROPOSE y REQUEST** piden o proponen hacer algo → su contenido es una **AgentAction**, envuelta en `new Action(AID, accion)` para indicar **quién** la hace.
* Un **Concept** (`Libro`) nunca va solo: siempre va dentro de una acción o de un predicado.

La clase `OntologiaSubastas` es el "mapa" (los esquemas): dice qué elementos existen y qué campos tiene cada uno. Es un **Singleton** (`getInstance()`), porque la ontología no cambia durante la ejecución. Las demás clases son los **beans**: los objetos con los datos reales.

Todo el paquete `subastas.ontologia` lo ha **generado el OntologyBeanGenerator** a partir del proyecto de Protégé (carpeta `protege/`). El generador crea, para cada elemento:

* una **interfaz** (`Pujar`, `Libro`...) con los getters y setters, en `ontologia/`, y
* una **clase que la implementa** (`DefaultPujar`, `DefaultLibro`...), en `ontologia/impl/`.

Por eso los objetos **se crean** con `new DefaultPujar()` y **se leen** con la interfaz (`instanceof Pujar`, `getPrecio()`).

Al código generado solo se le han hecho **dos cambios a mano**, ambos en `OntologiaSubastas.java` y comentados allí:

1. **El nombre.** El generador la llamó `IbrowOntology` (su nombre por defecto) y se renombró a `OntologiaSubastas`.
2. **Las 11 líneas `add(...)`.** El generador registraba las interfaces (`Pujar.class`), pero los objetos que se envían son `DefaultPujar`. JADE busca en la ontología la **clase exacta** del objeto y fallaba con `No schema found for class DefaultPujar`. Ahora se registran las clases `Default...`.

### Cómo se usa en el código (`Protocolo.java`)

1. **Registrar** el lenguaje y la ontología, en el `setup()` de cada agente:

   ```java
   Protocolo.registrarOntologia(this);
   //   getContentManager().registerLanguage(new SLCodec());
   //   getContentManager().registerOntology(OntologiaSubastas.getInstance());
   ```

2. **Enviar**: se crea el objeto y se mete en el mensaje.

   ```java
   Pujar pujar = new DefaultPujar();
   pujar.setLibro(Protocolo.libro("Dune"));
   pujar.setPrecio(25);
   Protocolo.rellenar(myAgent, cfp, new Action(myAgent.getAID(), pujar));
   //   cfp.setLanguage("fipa-sl");  cfp.setOntology("OntologiaSubastas");
   //   getContentManager().fillContent(cfp, ...);
   ```

3. **Recibir**: se saca el objeto del mensaje y se mira qué es con `instanceof`.

   ```java
   ContentElement contenido = Protocolo.extraer(myAgent, msg);   // getContentManager().extractContent(msg)
   Object accion = Protocolo.accion(contenido);                  // lo que hay dentro del Action
   if (accion instanceof Pujar) { ... ((Pujar) accion).getPrecio() ... }
   ```

   Si el mensaje no usa `OntologiaSubastas` o su contenido no la cumple, `extraer()` devuelve `null` y se responde **NOT_UNDERSTOOD**.

### Cómo se ve en el Sniffer

Los mensajes llevan `language = fipa-sl` y `ontology = OntologiaSubastas`. El contenido está en **SL**, el lenguaje de contenido estándar de FIPA:

```
CFP     ((action (agent-identifier :name vendedor@...) (Ofertar :libro (Libro :titulo Dune) :precio 25)))
INFORM  ((SubastaAdjudicada (Libro :titulo Dune) comprador1 35))
```

En los predicados, SL escribe los campos en orden (libro, ganador, precio) sin poner su nombre.

## 1. La idea en una frase

El vendedor tiene **un comportamiento (`SubastaBehaviour`) por cada libro** que subasta. Cada uno lleva su subasta con su propio **conversation-id**, así que varias subastas pueden ir a la vez sin que se mezclen los mensajes. Los compradores son **reactivos**: solo responden a lo que les llega.

## 2. Los mensajes (protocolo FIPA English Auction)

Todos llevan `protocol = fipa-auction-english`, `language = fipa-sl`, `ontology = OntologiaSubastas` y el `conversation-id` de su subasta.

| Paso | Performativa | De → a | Contenido (ontología) | Para qué |
|------|--------------|--------|----------------------|----------|
| 1 | `INFORM` | vendedor → compradores de la sala | `SubastaIniciada(Libro(Dune), 20, 5)` | *inform-start-of-auction* del diagrama |
| 2 | `CFP` | vendedor → compradores de la sala | `Action(vendedor, Ofertar(Libro(Dune), 25))` | "¿Quién puja 25?" Lleva `reply-with = …-ronda-2` |
| 3 | `PROPOSE` | comprador → vendedor | `Action(comprador, Pujar(Libro(Dune), 25))` | Levantar la mano. Lleva `in-reply-to = …-ronda-2` |
| 4 | `ACCEPT_PROPOSAL` | vendedor → primero que pujó | `PujaAceptada(Libro(Dune), 25)` | Tu puja es la buena |
| 4 | `REJECT_PROPOSAL` | vendedor → el resto | `PujaRechazada(Libro(Dune), 25)` | Tu puja no cuenta (otro pujó antes, o llegó tarde) |
| 5 | `INFORM` | vendedor → compradores | `SubastaAdjudicada(Libro(Dune), comprador1, 35)` (o `SubastaDesierta`, `SubastaCancelada`) | Fin de subasta (*inform-2*) |
| 6 | `REQUEST` | vendedor → ganador | `Action(ganador, Pagar(Libro(Dune), 35))` | Cerrar la venta (el *request* del final del diagrama) |
| 7 | `INFORM` | ganador → vendedor | `PagoRealizado(Libro(Dune), 35)` | Venta completada |
| – | `NOT_UNDERSTOOD` | cualquiera | – | Respuesta a un mensaje que no se entiende o no cumple la ontología (requisito FIPA) |

**Por qué hay ACCEPT/REJECT en cada ronda:** lo dice la propia especificación FIPA. En una sala física todos ven quién levanta la mano, pero entre agentes no, así que cada pujador necesita saber si su puja ha sido la aceptada.

## 3. Reglas de cada ronda (`cerrarRonda()`)

El vendedor manda el CFP, espera **10 s** y cuenta los PROPOSE que han llegado **en orden de llegada**:

* **0 pujas y ya había alguien ganando** → gana el primero de la ronda anterior, al precio de la ronda anterior.
* **0 pujas y nunca ha pujado nadie** (primera ronda vacía) → no hay ronda anterior de la que sacar ganador: la subasta queda **desierta** y se avisa con un INFORM `subasta-desierta`.
* **1 puja** → ese comprador gana, al precio actual.
* **2 o más pujas** → el primero va ganando (ACCEPT), al resto REJECT, se sube el precio y nueva ronda.

Ejemplo de los apuntes: a 5000 pujan A (primero) y B → se sube a 5500 → nadie → **gana A y paga 5000**.

## 4. Cómo se evita que se mezclen los mensajes

Hay dos niveles:

1. **conversation-id = una subasta.** Cada `SubastaBehaviour` lee solo con `receive(MessageTemplate.MatchConversationId(id))`. Una puja de Dune nunca la puede leer la subasta del Quijote, aunque las dos sean del mismo vendedor.
2. **reply-with / in-reply-to = una ronda.** El CFP de la ronda 3 lleva `reply-with = vendedor-subasta-1-ronda-3`. El comprador responde con `createReply()`, que copia ese valor en `in-reply-to`. Si llega tarde una puja de la ronda 2, el vendedor ve que no es de la ronda actual y la rechaza con `REJECT_PROPOSAL` (`puja-fuera-de-tiempo`). Esto es lo del "reply-with" que comentó el profesor.

Además, el vendedor tiene un `CyclicBehaviour` (`MensajesSueltosBehaviour`) que recoge los mensajes de subastas ya terminadas, para que no se queden acumulados en la cola.

## 5. La sala de subastas = páginas amarillas (DF)

* Un comprador **entra en la sala** registrándose en el DF con el servicio `comprador-libros`, y **sale** dándose de baja (botón de su ventana, o al morir en `takeDown()`).
* El vendedor **consulta el DF al empezar cada ronda**. Así, un comprador que entra a mitad recibe el CFP desde la siguiente ronda, y uno que sale deja de recibirlo. No hace falta ningún mensaje especial de "me voy".
* El INFORM de inicio solo lo reciben los que estaban al empezar. Un comprador que entra después no lo necesita: el CFP ya dice libro y precio.

## 6. El comprador reactivo

Cuando le llega un CFP hace las dos comprobaciones de los apuntes:

1. ¿El libro está en su mapa de intereses? (sin distinguir mayúsculas)
2. ¿El precio es menor o igual que su máximo?

Si se cumplen las dos, manda PROPOSE. Si no, **no manda nada**. El **máximo nunca sale del agente**: en el PROPOSE solo va el precio de la ronda.

Los libros de interés se dan por argumentos o desde la ventana, en cualquier momento, **aunque no exista todavía la subasta**. Cuando el vendedor la empiece, el comprador participará. Al comprar un libro, lo quita de sus intereses.

## 7. Por qué el vendedor no se bloquea (comportamientos colaborativos)

Un agente JADE tiene **un solo hilo**. Si una subasta usara `blockingReceive()`, congelaría las demás. Por eso `SubastaBehaviour` hace:

```java
ACLMessage msg = myAgent.receive(plantilla);
if (msg != null) { procesar(msg); return; }
long resto = finRonda - System.currentTimeMillis();
if (resto <= 0) cerrarRonda();
else block(resto);   // cede la CPU; se despierta al llegar un mensaje o al acabar el tiempo
```

`block(ms)` es la clave: saca el comportamiento de la lista de activos hasta que llega un mensaje **o** pasa el tiempo. Así el mismo agente lleva N subastas a la vez.

`SubastaBehaviour` hereda de `Behaviour` y funciona como **máquina de estados** (`INICIO → RONDA → … → ESPERANDO_PAGO → TERMINADA`). `done()` devuelve `true` al llegar a `TERMINADA`, y JADE lo quita de la lista.

## 8. Interfaz gráfica e hilos

Swing tiene su propio hilo. Dos reglas:

* **Ventana → agente:** la ventana no toca el estado del agente directamente. Añade un `OneShotBehaviour` (`pedirNuevaSubasta`, `pedirCancelar`, `pedirCambioSala`), que luego se ejecuta en el hilo del agente.
* **Agente → ventana:** se actualiza con `SwingUtilities.invokeLater(...)`.

Los intereses del comprador se modifican desde los dos hilos, así que están en un `ConcurrentHashMap`.

## 9. Decisiones tomadas (y alternativas)

| Decisión | Por qué | Alternativa |
|----------|---------|-------------|
| **Opción A:** solo responde el interesado; ronda de 10 s fijos | Es lo que dibuja el diagrama FIPA (no hay REFUSE en la subasta inglesa) y el enunciado ya obliga a esperar 10 s entre pujas, así que el inconveniente de la opción A desaparece | Opción B: los demás responden `REFUSE` |
| El CFP va a **todos** los compradores de la sala y cada uno filtra | Es lo que dicen los apuntes: el comprador comprueba si el libro le interesa | Que el comprador publique sus títulos en el DF y el vendedor envíe solo a los interesados (menos flechas en el Sniffer) |
| Subasta sin ninguna puja en la primera ronda: desierta | Es lo que dice el enunciado: sin ronda anterior no hay a quién adjudicar | Mantenerla abierta repitiendo el precio de salida hasta que llegue alguien |
| El ganador responde al REQUEST directamente con INFORM, sin AGREE | El pago es inmediato; FIPA-Request permite omitir el AGREE | Mandar AGREE + INFORM |
| Los libros se ponen a la venta desde la ventana del vendedor en cualquier momento (los argumentos son solo un atajo) | Lo pidió el profesor | – |

**Decisiones de la ontología (práctica 7):**

| Decisión | Por qué | Alternativa |
|---|---|---|
| `ganador` es un `String` (el nombre del agente) | Es lo más sencillo, y el comprador solo necesita compararlo con su nombre | Usar el concepto `AID` que trae la ontología base de JADE |
| Cada mensaje del protocolo tiene su propio elemento: `Ofertar` (CFP), `Pujar` (PROPOSE), `PujaAceptada` / `PujaRechazada` (ACCEPT / REJECT) | Así el contenido dice exactamente qué es cada mensaje; con `Pujar` en el CFP parecería que el vendedor puja | Reutilizar `Pujar` en el CFP y en ACCEPT/REJECT (lo que hacía la primera versión) |
| La ronda no va en el contenido | Ya la identifica el `reply-with` del CFP | Añadir un slot `ronda` a `Pujar` |

**Supuestos de los apuntes (no se controlan):** el comprador que va ganando no se va; el vendedor es honesto; un comprador puede estar en varias subastas, incluso del mismo libro.

## 10. Varios vendedores

No hace falta cambiar nada: el conversation-id incluye el nombre del vendedor (`vendedorB-subasta-1`), así que se puede lanzar otro `VendedorAgent` y los compradores participan en sus subastas igual. Esto es lo que decía el profesor de que "mover el comportamiento a otro agente" es fácil.

## 11. Preguntas probables en la defensa

* **¿Cómo sabe el vendedor que se ha acabado la ronda?** Por tiempo: a los 10 s (`finRonda`). Con la opción A no puede saberlo antes.
* **¿Qué pasa si una puja llega tarde?** Su `in-reply-to` no coincide con la ronda actual: se rechaza con REJECT_PROPOSAL.
* **¿Por qué no usas `blockingReceive`?** Congelaría el único hilo del agente y pararía las otras subastas.
* **¿Qué es una ontología y para qué la usáis?** Es el vocabulario común de los agentes: define que existe un Libro con un título, la acción Pujar con un libro y un precio, etc. Gracias a ella los mensajes llevan objetos con una estructura fija en vez de texto inventado, y si un mensaje no la cumple se detecta (NOT_UNDERSTOOD).
* **¿Por qué SubastaAdjudicada es un Predicate y Pujar una AgentAction?** Porque un INFORM cuenta un hecho (verdadero o falso) y un CFP/PROPOSE propone hacer algo.
* **¿Qué hace `fillContent` / `extractContent`?** Convierten el objeto Java en texto SL para meterlo en el mensaje, y al revés.
* **¿Dónde está el máximo del comprador?** Solo en su mapa `intereses`. Nunca se envía.
* **¿Cómo entra y sale un comprador?** Registrándose y dándose de baja en el DF. El vendedor consulta el DF en cada ronda.
* **¿Quién gana si pujan varios a la vez?** El primero cuyo PROPOSE llega a la cola del vendedor (lista `pujas` en orden de llegada).
