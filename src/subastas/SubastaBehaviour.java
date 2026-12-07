package subastas;

import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import subastas.ontologia.*;
import subastas.ontologia.impl.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Comportamiento que lleva UNA subasta inglesa de UN libro.
 *
 * Para subastar varios libros a la vez, el vendedor crea varias instancias
 * de este comportamiento, cada una con sus propios parametros. Cada instancia
 * usa su propio conversation-id y solo lee los mensajes con ese id, asi que
 * los mensajes de una subasta nunca se mezclan con los de otra.
 *
 * Funciona como una pequena maquina de estados:
 *   INICIO -> RONDA -> RONDA -> ... -> ESPERANDO_PAGO -> TERMINADA
 */
public class SubastaBehaviour extends Behaviour {

    private enum Estado { INICIO, RONDA, ESPERANDO_PAGO, TERMINADA }

    private final VendedorAgent vendedor;
    private final String id;          // conversation-id de esta subasta
    private final String libro;
    private final int incremento;
    private final MessageTemplate plantilla;

    private Estado estado = Estado.INICIO; // estado actual de la subasta
    private int precio;               // precio de la ronda actual
    private int ronda = 0;
    private String replyWithRonda;    // identifica la ronda actual (reply-with del CFP)
    private long finRonda;            // instante en que se cierra la ronda actual

    // PROPOSE recibidos en la ronda actual, en orden de llegada (el primero gana la ronda)
    private final List<ACLMessage> pujas = new ArrayList<>();

    // Ganador provisional: el primero que pujo en la ultima ronda con varias pujas
    private AID lider = null;
    private int precioLider = 0;

    private AID ganador = null;
    private int precioFinal = 0;
    private long finPago;
    private String textoEstado = "Iniciando";

    public SubastaBehaviour(VendedorAgent vendedor, String id, String libro, int precioSalida, int incremento) {
        super(vendedor);
        this.vendedor = vendedor;
        this.id = id; // el id seria: nombreAgente-subasta-N
        this.libro = libro;
        this.precio = precioSalida;
        this.incremento = incremento;
        //IMPORTANTE le ponemos como plantilla el conversation-id de esta subasta para que CADA SUBASTA SOLO LEA MENSAJES DE Su CONVERSACIÓN(su subasta)
        this.plantilla = MessageTemplate.MatchConversationId(id);
    }

    @Override
    //IMPORTANTE, Cicli de vida del agente, lo llama el propio motor interno de JADE llama repetidamente hasta que done() devuelve true. Cada vez que se llama, hace lo que toca segun el estado actual.
    public void action() {
        switch (estado) {
            case INICIO:
                iniciar();
                break;
            case RONDA:
                esperarPujas();
                break;
            case ESPERANDO_PAGO:
                esperarPago();
                break;
            default:
                break;
        }
    }

    @Override
    //IMPORTANTE, JADE llama a este metodo para saber si el comportamiento ha terminado. Cuando devuelve true, JADE elimina el comportamiento de la lista de comportamientos activos del agente.
    public boolean done() {
        return estado == Estado.TERMINADA;
    }

    // ------------------------------------------------------------------
    // Estados
    // ------------------------------------------------------------------

    /** inform-start-of-auction a todos los compradores de la sala y primera ronda. */
    private void iniciar() {
        List<AID> compradores = vendedor.buscarCompradores(); // Se consulta el DF para ver quienes estan en la sala
        // Se envia un INFORM de inicio de subasta a todos los compradores de la sala.
        // Contenido: predicado SubastaIniciada(libro, precioSalida, incremento)
        SubastaIniciada inicio = new DefaultSubastaIniciada(); // clase generada en ontologia/impl
        inicio.setLibro(Protocolo.libro(libro));
        inicio.setPrecioSalida(precio);
        inicio.setIncremento(incremento);
        enviar(ACLMessage.INFORM, compradores, inicio);
        log("INFORM inicio de subasta enviado a " + compradores.size() + " compradores " + "(precio de salida " + precio + ", incremento " + incremento + ")");
        nuevaRonda();
    }

    /** Recoge los PROPOSE(pujas)de la ronda hasta que pasan los 10 segundos. */
    private void esperarPujas() {
        // Solo se procesan los mensajes de la ronda actual (reply-with del CFP)
        ACLMessage msg = myAgent.receive(plantilla);
        if (msg != null) {
            procesarMensajeEnRonda(msg);
            return;
        }
        long resto = finRonda - System.currentTimeMillis();
        if (resto <= 0) {
            // Se acabo el tiempo de la ronda, se decide que pasa con la subasta
            cerrarRonda();
        } else {
            block(resto); // se despierta al llegar un mensaje o al acabar el tiempo
        }
    }

    /** Tras adjudicar el libro, espera el INFORM del ganador confirmando el pago. */
    private void esperarPago() {
        ACLMessage msg = myAgent.receive(plantilla);
        if (msg != null) {
            // Si el ganador confirma el pago, se termina la subasta.
            if (msg.getPerformative() == ACLMessage.INFORM && msg.getSender().equals(ganador)) {
                log("INFORM de " + ganador.getLocalName() + ": pago recibido. VENTA COMPLETADA ("
                        + libro + " por " + precioFinal + ")");
                terminar("Vendido a " + ganador.getLocalName() + " por " + precioFinal);

            //Si llega un PROPOSE de otro comprador, se le rechaza porque ya no hay subasta.
            } else if (msg.getPerformative() == ACLMessage.PROPOSE) {
                rechazarPujaFueraDeTiempo(msg);
            }
            return;
        }
        long resto = finPago - System.currentTimeMillis();
        // Si se acabo el tiempo de espera del pago, se termina la subasta adjudicando al ganador aunque no haya confirmado el pago
        if (resto <= 0) {
            log("El ganador no ha confirmado el pago a tiempo");
            terminar("Adjudicado a " + ganador.getLocalName() + " (pago sin confirmar)");
        } else {
            block(resto);
        }
    }

    // ------------------------------------------------------------------
    // Rondas
    // ------------------------------------------------------------------

    /** Envia el CFP de una nueva ronda a todos los compradores que estan ahora en la sala. */
    private void nuevaRonda() {
        estado = Estado.RONDA; // actualizamos el estado de la subasta a RONDA, para que action() sepa que toca esperar pujas
        ronda++;
        pujas.clear(); // se borran las pujas de la ronda anterior
        replyWithRonda = id + "-ronda-" + ronda;
        finRonda = System.currentTimeMillis() + Protocolo.TIEMPO_RONDA;

        // IMPORTANTE, Se consulta el DF en cada ronda, asi los que entran reciben el CFP
        // y los que salen dejan de recibirlo.
        List<AID> compradores = vendedor.buscarCompradores();
        //Enviar el Call For Proposal (CFP) a todos los compradores de la sala.
        // Contenido: accion Ofertar(libro, precio), envuelta en un Action con el AID del vendedor, que es quien oferta
        Ofertar oferta = new DefaultOfertar(); // clase generada en ontologia/impl
        oferta.setLibro(Protocolo.libro(libro));
        oferta.setPrecio(precio);
        ACLMessage cfp = crearMensaje(ACLMessage.CFP, compradores, new Action(myAgent.getAID(), oferta));
        cfp.setReplyWith(replyWithRonda); // Se pone reply-with para que los compradores puedan indicar a que ronda responde su PROPOSE
        cfp.setReplyByDate(new Date(finRonda)); // Se pone reply-by para que los compradores sepan que tienen 10 s para responder
        myAgent.send(cfp);

        textoEstado = "Ronda " + ronda + " en curso";
        log("Ronda " + ronda + ": CFP a " + precio + " enviado a " + compradores.size() + " compradores. Esperando " + (Protocolo.TIEMPO_RONDA / 1000) + " s");
        vendedor.actualizarGUI(this);
    }

    /** Procesa un mensaje recibido durante la ronda actual. Se ignoran los mensajes de rondas anteriores.
     * Se guardan los PROPOSE en orden de llegada, para adjudicar al primero que puje si hay varias pujas.
     */
    private void procesarMensajeEnRonda(ACLMessage msg) {
        String quien = msg.getSender().getLocalName(); //cogemos el nombre del agente que ha enviado el mensaje
        switch (msg.getPerformative()) {
            case ACLMessage.PROPOSE:
                // in-reply-to dice a que ronda responde: si no es la actual, llega tarde
                boolean deEstaRonda = replyWithRonda.equals(msg.getInReplyTo()); // comrpobamos si el mensaje es de la ronda actual o de una ronda anterior
                if (!esPuja(msg)) {
                    // El contenido no cumple la ontologia (no es una accion Pujar): no se entiende
                    noEntendido(msg);
                } else if (!deEstaRonda) {
                    //Envia un REJECT al PROPOSE que ha llegado tarde (no es de la ronda actual)
                    rechazarPujaFueraDeTiempo(msg);
                } else if (yaHaPujado(msg.getSender())) {
                    log("Ronda " + ronda + ": PROPOSE repetido de " + quien + " (se ignora)");
                } else {
                    //Si el mensaje es de la ronda actual, se guarda en la lista de pujas y se actualiza la GUI
                    pujas.add(msg);
                    log("Ronda " + ronda + ": PROPOSE de " + quien + " a " + precio + " (puja n. " + pujas.size() + " de la ronda)");
                    vendedor.actualizarGUI(this);
                }
                break;
            case ACLMessage.NOT_UNDERSTOOD:
                log("NOT_UNDERSTOOD recibido de " + quien);
                break;
            default:
                // Si el mensaje no es PROPOSE ni NOT_UNDERSTOOD, se responde con NOT_UNDERSTOOD
                noEntendido(msg);
        }
    }

    /** Han pasado los 10 s, se decide que pasa con la subasta. */
    private void cerrarRonda() {
        int n = pujas.size();
        log("Fin de la ronda " + ronda + " (precio " + precio + "): " + n + " pujas");

        if (n == 0) {
            if (lider == null) {
                // Nadie ha pujado nunca, no hay ronda anterior de la que sacar ganador.
                // La subasta se cierra desierta.
                SubastaDesierta desierta = new DefaultSubastaDesierta(); // clase generada en ontologia/impl
                desierta.setLibro(Protocolo.libro(libro));
                enviar(ACLMessage.INFORM, vendedor.buscarCompradores(), desierta);
                log("Nadie puja al precio de salida: subasta DESIERTA (INFORM a los compradores)");
                terminar("Desierta (nadie pujo)");
            } else {
                // Nadie acepta el nuevo precio, gana el primero que pujo en la ronda anterior
                log("Nadie acepta " + precio + ". Gana el primero de la ronda anterior: " + lider.getLocalName() + " por " + precioLider);
                adjudicar(lider, precioLider); //INFORM fin de subasta a todos + REQUEST de pago al ganador
            }
        } else if (n == 1) {
            // Un unico comprador interesad, es el ganador, al precio actual
            ACLMessage unica = pujas.get(0);
            responder(unica, ACLMessage.ACCEPT_PROPOSAL);
            log("Unica puja: gana " + unica.getSender().getLocalName() + " por " + precio);
            adjudicar(unica.getSender(), precio);
        } else {
            // Varias pujas, el primero va ganando, al resto se le rechaza y se sube el precio
            ACLMessage primera = pujas.get(0);
            lider = primera.getSender();
            precioLider = precio;
            //Le enviamos un ACCEPT al primero en la puja y un REJECT a todos los demás
            responder(primera, ACLMessage.ACCEPT_PROPOSAL);
            for (int i = 1; i < n; i++) {
                responder(pujas.get(i), ACLMessage.REJECT_PROPOSAL);
            }
            log("Va ganando " + lider.getLocalName() + " (fue el primero). Se sube el precio a " + (precio + incremento));
            precio += incremento;
            nuevaRonda();
        }
    }

    /** inform de fin de subasta a todos + request de pago al ganador. */
    private void adjudicar(AID quien, int precioVenta) {
        ganador = quien;
        precioFinal = precioVenta;

        List<AID> compradores = vendedor.buscarCompradores();
        // IMPORTANTE, Por si el ganador ha salido de la sala, que reciba el INFORM de fin de subasta
        if (!compradores.contains(ganador)) compradores.add(ganador);
        // Contenido: predicado SubastaAdjudicada(libro, ganador, precio)
        SubastaAdjudicada fin = new DefaultSubastaAdjudicada(); // clase generada en ontologia/impl
        fin.setLibro(Protocolo.libro(libro));
        fin.setGanador(ganador.getLocalName());
        fin.setPrecio(precioFinal);
        enviar(ACLMessage.INFORM, compradores, fin);

        // Solo se envia el REQUEST de pago al ganador, no a todos los compradores
        List<AID> soloGanador = new ArrayList<>(); //lo metemos en una lista porque enviar() espera una lista de receptores
        soloGanador.add(ganador);
        // Contenido: accion Pagar(libro, precio). El Action lleva el AID del ganador, que es quien debe hacerla
        Pagar pagar = new DefaultPagar(); // clase generada en ontologia/impl
        pagar.setLibro(Protocolo.libro(libro));
        pagar.setPrecio(precioFinal);
        enviar(ACLMessage.REQUEST, soloGanador, new Action(ganador, pagar));

        log("INFORM fin de subasta a " + compradores.size() + " compradores y REQUEST de pago a " + ganador.getLocalName());
        estado = Estado.ESPERANDO_PAGO;
        finPago = System.currentTimeMillis() + Protocolo.TIEMPO_PAGO;
        textoEstado = "Esperando pago de " + ganador.getLocalName();
        vendedor.actualizarGUI(this);
    }

    /** Llamado (desde el hilo del agente) cuando se pulsa "Cancelar" en la interfaz. */
    public void cancelar() {
        if (estado != Estado.RONDA && estado != Estado.INICIO) return;
        SubastaCancelada cancelada = new DefaultSubastaCancelada(); // clase generada en ontologia/impl
        cancelada.setLibro(Protocolo.libro(libro));
        enviar(ACLMessage.INFORM, vendedor.buscarCompradores(), cancelada);
        log("Subasta CANCELADA por el vendedor");
        terminar("Cancelada");
        restart();
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private void terminar(String texto) {
        estado = Estado.TERMINADA;
        textoEstado = texto;
        vendedor.actualizarGUI(this);
    }

    /// Devuelve true si el comprador ya ha pujado en la ronda actual (solo se permite una puja por ronda)
    private boolean yaHaPujado(AID comprador) {
        for (ACLMessage p : pujas) {
            if (p.getSender().equals(comprador)) return true;
        }
        return false;
    }

    ///Envia un REJECT a un PROPOSE que ha llegado tarde (no es de la ronda actual)
    private void rechazarPujaFueraDeTiempo(ACLMessage msg) {
        responder(msg, ACLMessage.REJECT_PROPOSAL);
        log("PROPOSE de " + msg.getSender().getLocalName() + " fuera de tiempo (no es de la ronda actual): REJECT");
    }

    /**
     * Responde a un PROPOSE con ACCEPT_PROPOSAL o REJECT_PROPOSAL, manteniendo conversation-id e in-reply-to.
     * Contenido: el predicado PujaAceptada o PujaRechazada con el libro y el precio de la puja.
     */
    private void responder(ACLMessage propuesta, int performativa) {
        ACLMessage resp = propuesta.createReply(); // copia tambien el lenguaje y la ontologia
        resp.setPerformative(performativa);
        resp.setProtocol(Protocolo.PROTOCOLO);
        boolean aceptada = (performativa == ACLMessage.ACCEPT_PROPOSAL);
        Protocolo.rellenar(myAgent, resp, Protocolo.resultadoPuja(myAgent, propuesta, aceptada));
        myAgent.send(resp);
    }

    /** Comprueba con la ontologia que el contenido del PROPOSE es una accion Pujar. */
    private boolean esPuja(ACLMessage msg) {
        ContentElement contenido = Protocolo.extraer(myAgent, msg);
        return Protocolo.accion(contenido) instanceof Pujar;
    }

    /** Responde NOT_UNDERSTOOD a un mensaje que no se entiende (requisito FIPA). */
    private void noEntendido(ACLMessage msg) {
        ACLMessage resp = msg.createReply();
        resp.setPerformative(ACLMessage.NOT_UNDERSTOOD);
        myAgent.send(resp);
        log("Mensaje no entendido de " + msg.getSender().getLocalName() + ": se responde NOT_UNDERSTOOD");
    }

    /// Crea un mensaje con el conversation-id de esta subasta y lo envia a los receptores
    private ACLMessage crearMensaje(int performativa, List<AID> receptores, ContentElement contenido) {
        ACLMessage msg = new ACLMessage(performativa);
        for (AID r : receptores) msg.addReceiver(r); // addReceiver() añade un receptor al mensaje que sirve
        msg.setProtocol(Protocolo.PROTOCOLO);
        msg.setConversationId(id);
        Protocolo.rellenar(myAgent, msg, contenido); // objeto de la ontologia -> contenido del mensaje
        return msg;
    }

    private void enviar(int performativa, List<AID> receptores, ContentElement contenido) {
        if (receptores.isEmpty()) return;
        myAgent.send(crearMensaje(performativa, receptores, contenido));
    }

    private void log(String texto) {
        vendedor.log("[" + id + " '" + libro + "'] " + texto);
    }

    // Getters para la interfaz grafica
    public String getId() { return id; }
    public String getLibro() { return libro; }
    public int getPrecio() { return ganador != null ? precioFinal : precio; }
    public int getRonda() { return ronda; }
    public int getNumPujas() { return pujas.size(); }
    public String getLider() {
        if (ganador != null) return ganador.getLocalName();
        if (!pujas.isEmpty()) return pujas.get(0).getSender().getLocalName();
        return lider == null ? "-" : lider.getLocalName();
    }
    public String getTextoEstado() { return textoEstado; }
    public boolean estaActiva() { return estado != Estado.TERMINADA; }
}
