# Guía para entender y defender la práctica

## 1. La idea en una frase

El vendedor tiene **un comportamiento (`SubastaBehaviour`) por cada libro** que subasta. Cada uno lleva su subasta con su propio **conversation-id**, así que varias subastas pueden ir a la vez sin que se mezclen los mensajes. Los compradores son **reactivos**: solo responden a lo que les llega.

## 2. Los mensajes (protocolo FIPA English Auction)

Todos llevan `protocol = fipa-auction-english` y el `conversation-id` de su subasta.

| Paso | Performativa | De → a | Contenido de ejemplo | Para qué |
|------|--------------|--------|----------------------|----------|
| 1 | `INFORM` | vendedor → compradores de la sala | `inicio-subasta;libro=Dune;precio-salida=20;incremento=5` | *inform-start-of-auction* del diagrama |
| 2 | `CFP` | vendedor → compradores de la sala | `cfp;libro=Dune;precio=25;ronda=2` | "¿Quién paga 25?" Lleva `reply-with = …-ronda-2` |
| 3 | `PROPOSE` | comprador → vendedor | `puja;libro=Dune;precio=25` | Levantar la mano. Lleva `in-reply-to = …-ronda-2` |
| 4 | `ACCEPT_PROPOSAL` | vendedor → primero que pujó | `vas-ganando…` o `ganador…` | Tu puja es la buena |
| 4 | `REJECT_PROPOSAL` | vendedor → el resto | `va-ganando-otro…` | Otro pujó antes |
| 5 | `INFORM` | vendedor → compradores | `fin-subasta;libro=Dune;ganador=comprador1;precio=35` | Fin de subasta (*inform-2*) |
| 6 | `REQUEST` | vendedor → ganador | `pagar;libro=Dune;precio=35` | Cerrar la venta (el *request* del final del diagrama) |
| 7 | `INFORM` | ganador → vendedor | `pago-realizado;libro=Dune;precio=35` | Venta completada |
| – | `NOT_UNDERSTOOD` | cualquiera | – | Respuesta a un mensaje que no se entiende (requisito FIPA) |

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

**Supuestos de los apuntes (no se controlan):** el comprador que va ganando no se va; el vendedor es honesto; un comprador puede estar en varias subastas, incluso del mismo libro.

## 10. Varios vendedores

No hace falta cambiar nada: el conversation-id incluye el nombre del vendedor (`vendedorB-subasta-1`), así que se puede lanzar otro `VendedorAgent` y los compradores participan en sus subastas igual. Esto es lo que decía el profesor de que "mover el comportamiento a otro agente" es fácil.

## 11. Preguntas probables en la defensa

* **¿Cómo sabe el vendedor que se ha acabado la ronda?** Por tiempo: a los 10 s (`finRonda`). Con la opción A no puede saberlo antes.
* **¿Qué pasa si una puja llega tarde?** Su `in-reply-to` no coincide con la ronda actual: se rechaza con REJECT_PROPOSAL.
* **¿Por qué no usas `blockingReceive`?** Congelaría el único hilo del agente y pararía las otras subastas.
* **¿Dónde está el máximo del comprador?** Solo en su mapa `intereses`. Nunca se envía.
* **¿Cómo entra y sale un comprador?** Registrándose y dándose de baja en el DF. El vendedor consulta el DF en cada ronda.
* **¿Quién gana si pujan varios a la vez?** El primero cuyo PROPOSE llega a la cola del vendedor (lista `pujas` en orden de llegada).
