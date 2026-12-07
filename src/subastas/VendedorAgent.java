package subastas;

import jade.content.ContentElement;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.WakerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agente vendedor. Cada libro que se subasta es una instancia de SubastaBehaviour.
 *
 * Los libros se pueden poner a la venta en cualquier momento desde la interfaz.
 * Opcionalmente tambien por argumentos: vendedor:subastas.VendedorAgent(Dune:20:5, Quijote:30:10)
 * (libro:precioSalida:incremento).
 */
public class VendedorAgent extends Agent {

    private VendedorGUI gui;
    private int contador = 0;
    // Todas las subastas creadas (activas y terminadas). Solo se usa desde el hilo del agente.
    private final Map<String, SubastaBehaviour> subastas = new LinkedHashMap<>();

    @Override
    protected void setup() {
        log("Vendedor " + getLocalName() + " listo");
        // Registra el lenguaje SL y la ontologia de la subasta en su ContentManager
        Protocolo.registrarOntologia(this);
        //Abre su interfaz grafica
        if (!GraphicsEnvironment.isHeadless()) {
            gui = new VendedorGUI(this);
        }

        // Recoge los mensajes que no pertenecen a ninguna subasta activa
        // (por ejemplo, una puja que llega cuando la subasta ya ha terminado).
        addBehaviour(new MensajesSueltosBehaviour());

        // Si se pasaron libros pasados por argumentos se ponen a la venta a los 3 s,
        // para dar tiempo a que arranquen los compradores.
        final Object[] args = getArguments();
        if (args != null && args.length > 0) {
            // Se lanza un WakerBehaviour para que se ejecute en el hilo del agente tras 3 s
            addBehaviour(new WakerBehaviour(this, 3000) {
                @Override
                // Lo que se ejecuta el wakerbehaviour tras 3 s
                protected void onWake() {
                    for (Object a : args) {
                        String[] p = a.toString().trim().split(":");
                        try {
                            nuevaSubasta(p[0].trim(), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim()));
                        } catch (Exception e) {
                            log("Argumento no valido (formato libro:precio:incremento): " + a);
                        }
                    }
                }
            });
        }
    }

    @Override
    // Termina el agente y cierra la interfaz
    protected void takeDown() {
        if (gui != null) gui.dispose();
        log("Vendedor " + getLocalName() + " terminado");
    }

    // ------------------------------------------------------------------
    // Llamados desde la interfaz (otro hilo):
    // IMPORTANTÍSIMO: se pasan al hilo del agentE con un OneShotBehaviour para no tocar el estado del agente desde fuera.
    // ------------------------------------------------------------------

    public void pedirNuevaSubasta(final String libro, final int precio, final int incremento) {
        addBehaviour(new OneShotBehaviour(this) {
            @Override
            public void action() {
                nuevaSubasta(libro, precio, incremento);
            }
        });
    }


    // Llamado desde la interfaz para cancelar una subasta activa. Se pasa al hilo del agente con un OneShotBehaviour.
    public void pedirCancelar(final String idSubasta) {
        addBehaviour(new OneShotBehaviour(this) {
            @Override
            public void action() {
                SubastaBehaviour s = subastas.get(idSubasta);
                if (s != null) s.cancelar();
            }
        });
    }

    // ------------------------------------------------------------------

    /** Crea una nueva instancia del comportamiento de subasta con sus parametros. */
    private void nuevaSubasta(String libro, int precioSalida, int incremento) {
        if (libro.isEmpty() || precioSalida <= 0 || incremento <= 0) {
            log("Datos de subasta no validos");
            return;
        }
        contador++;
        // conversation-id unico para cada subasta: nombreAgente-subasta-N
        String id = getLocalName() + "-subasta-" + contador; // conversation-id unico
        SubastaBehaviour s = new SubastaBehaviour(this, id, libro, precioSalida, incremento);
        subastas.put(id, s);
        addBehaviour(s);
        log("Nueva subasta " + id + ": '" + libro + "', salida " + precioSalida + ", incremento " + incremento);
    }

    /** Consulta las paginas amarillas, compradores que estan ahora mismo en la sala.
     *  Busca en las paginas amarillas los agentes que ofrecen el servicio de comprador-libros y devuelve sus AID. */
    public List<AID> buscarCompradores() {
        //AID = Agent ID, identificador unico de cada agente. Se usa para enviarle mensajes.
        List<AID> lista = new ArrayList<>(); //Lista vacía para ir guardando los compradores que encuentre en el DF
        DFAgentDescription plantilla = new DFAgentDescription(); // ficha de agente en blanco para buscar en el DF
        ServiceDescription sd = new ServiceDescription(); // ficha de servicio en blanco para buscar en el DF
        sd.setType(Protocolo.SERVICIO_COMPRADOR); // tipo de servicio que buscamos
        plantilla.addServices(sd); // mete la ficha de servicio en la ficha de agente para buscar en el DF
        try {
            for (DFAgentDescription d : DFService.search(this, plantilla)) {
                lista.add(d.getName()); // array con los AID de los agentes que ofrecen el servicio de comprador-libros
            }
        } catch (FIPAException e) {
            log("Error consultando el DF: " + e.getMessage());
        }
        return lista;
    }

    /** Llamado desde el comportamiento de subasta para actualizar la GUI. */
    public void actualizarGUI(SubastaBehaviour s) {
        if (gui != null) gui.actualizar(s);
    }

    public void log(String texto) {
        String linea = Protocolo.hora() + " [" + getLocalName() + "] " + texto;
        System.out.println(linea);
        if (gui != null) gui.log(linea);
    }

    /**
     * Atiende los mensajes cuyo conversation-id no es el de ninguna subasta activa,
     * para que no se queden acumulados en la cola del agente.
     */
    private class MensajesSueltosBehaviour extends CyclicBehaviour {
        private final MessageTemplate sueltos = new MessageTemplate(
                (MessageTemplate.MatchExpression) msg -> {
                    SubastaBehaviour s = subastas.get(msg.getConversationId());
                    return s == null || !s.estaActiva();
                });

        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(sueltos);
            if (msg == null) {
                block();
                return;
            }
            String quien = msg.getSender().getLocalName();
            // Si el mensaje es de una subasta que ya ha terminado, se responde con REJECT_PROPOSAL
            if (subastas.containsKey(msg.getConversationId())) {
                // Mensaje tardio de una subasta que ya ha terminado
                if (msg.getPerformative() == ACLMessage.PROPOSE) {
                    ContentElement rechazo = Protocolo.resultadoPuja(myAgent, msg, false); // PujaRechazada(libro, precio)
                    ACLMessage r = msg.createReply();
                    if (rechazo != null) {
                        r.setPerformative(ACLMessage.REJECT_PROPOSAL);
                        r.setProtocol(Protocolo.PROTOCOLO);
                        Protocolo.rellenar(myAgent, r, rechazo);
                    } else {
                        r.setPerformative(ACLMessage.NOT_UNDERSTOOD); // el PROPOSE no trae una Pujar
                    }
                    send(r);
                }
                log("Mensaje tardio de " + quien + " para " + msg.getConversationId() + " (subasta terminada)");
            //Si el conversation-id no existe en absoluto
            } else if (msg.getPerformative() != ACLMessage.NOT_UNDERSTOOD) {
                ACLMessage r = msg.createReply();
                r.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                send(r);
                log("Mensaje no reconocido de " + quien + ": NOT_UNDERSTOOD");
            }
        }
    }
}
