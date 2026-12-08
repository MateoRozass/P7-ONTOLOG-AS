package subastas;

import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import subastas.ontologia.*;
import subastas.ontologia.impl.*;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Constantes y utilidades compartidas por el vendedor y los compradores.
 *
 * En la practica 7 el contenido de los mensajes ya no es texto inventado por nosotros,
 * sino objetos de la ontologia (paquete subastas.ontologia) codificados en lenguaje SL.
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

    private Protocolo() { }

    // ------------------------------------------------------------------
    // Ontologia
    // ------------------------------------------------------------------

    /**
     * Registra en el ContentManager del agente el lenguaje (SL) y la ontologia.
     * Se llama en el setup() de cada agente: sin esto no puede usar fillContent/extractContent.
     */
    public static void registrarOntologia(Agent agente) {
        agente.getContentManager().registerLanguage(new SLCodec());
        agente.getContentManager().registerOntology(OntologiaSubastas.getInstance());
    }

    /**
     * Mete un objeto de la ontologia en el contenido del mensaje (objeto Java -> texto SL).
     * Indica tambien en el mensaje que lenguaje y que ontologia se usan, como pide FIPA.
     */
    public static void rellenar(Agent agente, ACLMessage msg, ContentElement contenido) {
        msg.setLanguage(FIPANames.ContentLanguage.FIPA_SL);
        msg.setOntology(OntologiaSubastas.ONTOLOGY_NAME);
        try {
            agente.getContentManager().fillContent(msg, contenido);
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Error al rellenar el contenido: " + e.getMessage());
        }
    }

    /**
     * Saca el objeto de la ontologia del contenido de un mensaje (texto SL -> objeto Java).
     * Devuelve null si el mensaje no usa nuestra ontologia o su contenido no la cumple.
     */
    public static ContentElement extraer(Agent agente, ACLMessage msg) {
        if (!OntologiaSubastas.ONTOLOGY_NAME.equals(msg.getOntology())) return null;
        try {
            return agente.getContentManager().extractContent(msg);
        } catch (Codec.CodecException | OntologyException e) {
            return null;
        }
    }

    /**
     * Las AgentAction (Ofertar, Pujar, Pagar) viajan envueltas en un Action(quien, accion).
     * Esto devuelve la accion de dentro, o null si el contenido no es una accion.
     */
    public static Object accion(ContentElement contenido) {
        return (contenido instanceof Action) ? ((Action) contenido).getAction() : null;
    }

    /**
     * Contenido del ACCEPT_PROPOSAL / REJECT_PROPOSAL: el predicado PujaAceptada o PujaRechazada
     * con el libro y el precio de la accion Pujar que llego en el PROPOSE.
     * Devuelve null si el PROPOSE no trae una Pujar.
     */
    public static ContentElement resultadoPuja(Agent agente, ACLMessage propose, boolean aceptada) {
        Object accion = accion(extraer(agente, propose));
        if (!(accion instanceof Pujar)) return null;
        Pujar puja = (Pujar) accion;
        if (aceptada) {
            PujaAceptada p = new DefaultPujaAceptada(); // clase generada en ontologia/impl
            p.setLibro(puja.getLibro());
            p.setPrecio(puja.getPrecio());
            return p;
        }
        PujaRechazada p = new DefaultPujaRechazada(); // clase generada en ontologia/impl
        p.setLibro(puja.getLibro());
        p.setPrecio(puja.getPrecio());
        return p;
    }

    /** Crea el concepto Libro con su titulo. */
    public static Libro libro(String titulo) {
        Libro l = new DefaultLibro(); // clase generada en ontologia/impl
        l.setTitulo(titulo);
        return l;
    }

    /** Hora actual en formato HH:mm:ss para los mensajes de log. */
    public static String hora() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }
}
