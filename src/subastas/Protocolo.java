package subastas;

import jade.domain.FIPANames;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Constantes y utilidades compartidas por el vendedor y los compradores.
 *
 * El contenido de los mensajes es texto con el formato
 *     tipo;clave=valor;clave=valor
 * para que se lea bien en el Sniffer. Por ejemplo:
 *     cfp;libro=Dune;precio=25;ronda=2
 */
public final class Protocolo {

    /** Tipo de servicio con el que se anuncian los compradores en las paginas amarillas (DF). */
    public static final String SERVICIO_COMPRADOR = "comprador-libros";

    /** Protocolo FIPA que se usa en todos los mensajes de la subasta. */
    public static final String PROTOCOLO = FIPANames.InteractionProtocol.FIPA_ENGLISH_AUCTION;

    /** Tiempo entre dos pujas sucesivas (duracion de cada ronda), en milisegundos. */
    public static final long TIEMPO_RONDA = 10_000;

    /** Tiempo maximo que el vendedor espera la confirmacion del pago del ganador. */
    public static final long TIEMPO_PAGO = 10_000;

    // Primer campo del contenido de cada mensaje
    public static final String INICIO = "inicio-subasta";
    public static final String CFP = "cfp";
    public static final String PUJA = "puja";
    public static final String VAS_GANANDO = "vas-ganando";
    public static final String VA_GANANDO_OTRO = "va-ganando-otro";
    public static final String GANADOR = "ganador";
    public static final String FIN = "fin-subasta";
    public static final String CANCELADA = "subasta-cancelada";
    public static final String DESIERTA = "subasta-desierta";
    public static final String PAGAR = "pagar";
    public static final String PAGO_HECHO = "pago-realizado";
    public static final String FUERA_DE_TIEMPO = "puja-fuera-de-tiempo";

    private Protocolo() { }

    /** Devuelve el tipo del contenido (lo que va antes del primer ';'). */
    public static String tipo(String contenido) {
        if (contenido == null) return "";
        return contenido.split(";")[0].trim();   // "cfp;libro=Dune;precio=25" -> "cfp"
    }

    /** Devuelve el valor de una clave del contenido, o null si no esta. campo(contenido, "precio") busca precio= y devuelve "25" */
    public static String campo(String contenido, String clave) {
        if (contenido == null) return null;
        for (String parte : contenido.split(";")) {      // "precio=25"
            String[] claveValor = parte.split("=");       // ["precio", "25"]
            if (claveValor.length == 2 && claveValor[0].trim().equals(clave)) {
                return claveValor[1].trim();              // "25"
            }
        }
        return null;
    }

    /** Igual que campo(), pero convierte a entero (-1 si no es valido).*/
    public static int campoEntero(String contenido, String clave) {
        try {
            return Integer.parseInt(campo(contenido, clave));
        } catch (Exception e) {
            return -1;
        }
    }

    /** Hora actual en formato HH:mm:ss para los mensajes de log. */
    public static String hora() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }
}
