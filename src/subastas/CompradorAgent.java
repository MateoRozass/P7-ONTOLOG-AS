package subastas;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;

import java.awt.GraphicsEnvironment;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Agente comprador REACTIVO: no toma la iniciativa, solo responde a lo que le ofrecen.
 *
 * Tiene un conjunto de libros de interes, cada uno con el precio maximo que esta
 * dispuesto a pagar. Ese maximo solo lo conoce el comprador: nunca se envia.
 *
 * Los libros de interes se pueden indicar por argumentos al lanzar el agente
 *     c1:subastas.CompradorAgent(Dune:40, Quijote:60)
 * o en cualquier momento desde su interfaz. No hace falta que exista ya una
 * subasta del libro: cuando el vendedor la empiece, el comprador participara.
 */
public class CompradorAgent extends Agent {

    // libro -> precio maximo (ConcurrentHashMap porque tambien lo modifica la interfaz de GUI)
    private final Map<String, Integer> intereses = new ConcurrentHashMap<>();
    private volatile boolean enSala = false;
    private CompradorGUI gui;

    @Override
    /** Inicializa el agente: se registra en el DF y arranca el comportamiento reactivo. */
    protected void setup() {
        //Lee los argumentos(libro:maximo) y los añade a la lista de intereses
        Object[] args = getArguments();
        if (args != null) {
            for (Object a : args) {
                String[] p = a.toString().trim().split(":");
                try {
                    anadirInteres(p[0], Integer.parseInt(p[1].trim()));
                } catch (Exception e) {
                    System.out.println("Argumento no valido (formato libro:maximo): " + a);
                }
            }
        }
        if (!GraphicsEnvironment.isHeadless()) {
            gui = new CompradorGUI(this); // crea la interfaz en el hilo de Swing
        }
        // Se registra en el DF para que los vendedores le encuentren
        entrarEnSala();
        // Arranca el comportamiento reactivo que responde a los mensajes del vendedor
        addBehaviour(new RespuestaBehaviour());
        log("Comprador listo. Libros de interes: " + intereses);
    }

    @Override
    /**Termina el agente: se da de baja del DF y cierra la interfaz**/
    protected void takeDown() {
        salirDeSala();
        if (gui != null) gui.dispose();
        log("Comprador terminado");
    }

    // ------------------------------------------------------------------
    // Sala de subastas = registro en las paginas amarillas (DF)
    // ------------------------------------------------------------------

    /**El comprador se registra en el DF (páginas amarillas) y entra en la sala de subastas.
     *  Recibirá mensajes de los vendedores.
     **/
    private void entrarEnSala() {
        if (enSala) return;
        DFAgentDescription dfd = new DFAgentDescription(); //crear ficha de registro en el DF
        dfd.setName(getAID()); //coge el identificador del agente (AID) y lo pone en la ficha
        ServiceDescription sd = new ServiceDescription(); //crea una "tarjeta" para definir un servicio para el DF
        sd.setType(Protocolo.SERVICIO_COMPRADOR); //define el tipo de servicio que ofrece el agente(comprador-libros)
        sd.setName(getLocalName()); // define el nombre del servicio (nombre del agente)
        dfd.addServices(sd); //añade la ficha de servicio a la ficha del agente
        try {
            DFService.register(this, dfd); //se registra en el DF (páginas amarillas)
            enSala = true;
            log("ENTRA en la sala de subastas (registrado en el DF)");
        } catch (FIPAException e) {
            log("Error al registrarse en el DF: " + e.getMessage());
        }
        if (gui != null) gui.actualizarSala(enSala);
    }

    /**El comprador se da de baja del DF(páginas amarillas) y sale de la sala de subastas. No recibirá más mensajes de los vendedores.**/
    private void salirDeSala() {
        if (!enSala) return;
        try {
            DFService.deregister(this); // se da de baja del DF
        } catch (FIPAException e) {
            log("Error al darse de baja del DF: " + e.getMessage());
        }
        enSala = false;
        log("SALE de la sala de subastas (baja del DF)");
        if (gui != null) gui.actualizarSala(enSala);
    }

    /** IMPORTANTÍSIMO: este metodo se llama desde la interfaz, que es otro hilo y
     *  NO SE PEUDE TOCAR EL ESTADO DEL AGENTE DESDE FUERA ya que JADE no es thread-safe.
     *  Por eso se pasa al hilo del agente con un OneShotBehaviour. */
    public void pedirCambioSala(final boolean entrar) {
        addBehaviour(new OneShotBehaviour(this) {
            @Override
            public void action() {
                if (entrar) entrarEnSala(); else salirDeSala();
            }
        });
    }

    // ------------------------------------------------------------------
    // Libros de interes
    // ------------------------------------------------------------------

    public void anadirInteres(String libro, int maximo) {
        libro = libro.trim();
        if (libro.isEmpty() || maximo <= 0) return;
        quitarInteres(libro); // por si ya estaba escrito con otras mayusculas
        intereses.put(libro, maximo);
        if (gui != null) gui.actualizarIntereses(intereses);
    }
    //quitar un libro de la lista de intereses
    public void quitarInteres(String libro) {
        String clave = buscarClave(libro);
        if (clave != null) intereses.remove(clave);
        if (gui != null) gui.actualizarIntereses(intereses);
    }

    /** Devuelve el titulo tal como esta guardado (sin distinguir mayusculas), o null. */
    private String buscarClave(String libro) {
        for (String k : intereses.keySet()) {
            if (k.equalsIgnoreCase(libro.trim())) return k;
        }
        return null;
    }

    public Map<String, Integer> getIntereses() {
        return intereses;
    }

    public boolean isEnSala() {
        return enSala;
    }

    // ------------------------------------------------------------------
    // Comportamiento reactivo: responde a los mensajes del vendedor
    // ------------------------------------------------------------------

    //La clase RespuestaBehaviour es un comportamiento cíclico porque el comprador debe estar siempre atento a los mensajes del vendedor.
    private class RespuestaBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(); //recibe un mensaje de la cola de mensajes del agente
            if (msg == null) {
                block(); //Marca el comportamiento como bloqueado hasta que llegue un mensaje y cede el hilo del agente a otros comportamientos
                return;
            }
            // Si el mensaje no es del protocolo esperado, se envia un NOT_UNDERSTOOD al vendedor y se ignora
            if (!Protocolo.PROTOCOLO.equals(msg.getProtocol())) {
                noEntendido(msg);
                return;
            }
            // Extrae los datos del mensaje
            String c = msg.getContent();
            String tipo = Protocolo.tipo(c);
            String libro = Protocolo.campo(c, "libro");
            int precio = Protocolo.campoEntero(c, "precio");
            String sub = msg.getConversationId(); // conversation-id = identificador de la subasta. Obtiene el identificador de la conversación del mensaje (subasta)
            String vendedor = msg.getSender().getLocalName(); //cogemos el agente emisor y nos quedamos con su nombre local

            // Procesa el mensaje según su performativa y el tipo de contenido
            switch (msg.getPerformative()) {
                // CFP = Call For Proposal: El vendedor inicia una ronda o anuncia nuevo precio, evaluamos si pujar (PROPOSE) o pasar (REFUSE)
                case ACLMessage.CFP:
                    responderCFP(msg, libro, precio); //responde al CFP del vendedor (puja o pasa)
                    break;
                // El vendedor acepta nuestra puja en esta ronda (vamos ganando provisionalmente)
                case ACLMessage.ACCEPT_PROPOSAL:
                    // Si el vendedor nos comunica que somos el ganador de la subasta, actualizamos la GUI con el estado "Ganando (unica puja)".
                    if (Protocolo.GANADOR.equals(tipo)) {
                        log("[" + sub + "] ACCEPT: soy el unico que puja a " + precio);
                        actualizar(sub, libro, precio, "Ganando (unica puja)");
                    } else {
                        log("[" + sub + "] ACCEPT: voy ganando '" + libro + "' a " + precio);
                        actualizar(sub, libro, precio, "Voy ganando");
                    }
                    break;
                // REJECT = otro comprador ha pujado antes, el vendedor rechaza la propuesta del comprador
                case ACLMessage.REJECT_PROPOSAL:
                    // Si el vendedor nos comunica que otro comprador ha pujado antes, actualizamos la GUI con el estado "Va ganando otro".
                    log("[" + sub + "] REJECT: otro comprador pujo antes a " + precio
                            + (Protocolo.FUERA_DE_TIEMPO.equals(tipo) ? " (puja fuera de tiempo)" : ""));
                    actualizar(sub, libro, precio, "Va ganando otro");
                    break;
                // INFORM = el vendedor nos comunica el inicio de la subasta, su fin, que ha quedado desierta o que ha sido cancelada
                case ACLMessage.INFORM:
                    // Procesa los mensajes de tipo INFORM: inicio, fin, desierta o cancelada
                    procesarInform(sub, tipo, libro, c, vendedor);
                    break;
                // El vendedor solicita el pago/confirmación final tras haber ganado la subasta
                case ACLMessage.REQUEST:
                    // Si el vendedor nos solicita el pago tras haber ganado la subasta, procesamos el pago y enviamos un INFORM de confirmación.
                    if (Protocolo.PAGAR.equals(tipo)) {
                        pagar(msg, libro, precio);
                    } else {
                        noEntendido(msg);
                    }
                    break;
                // Cualquier otra performativa no esperada dentro del protocolo de subasta se envia NOT_UNDERSTOOD al vendedor y se ignora
                default:
                    noEntendido(msg);
            }
        }

        /** Las dos comprobaciones del comprador reactivo. */
        private void responderCFP(ACLMessage cfp, String libro, int precio) {
            String sub = cfp.getConversationId(); // cogemos el conversation-id = identificador conversación(subasta)
            String clave = (libro == null) ? null : buscarClave(libro); // busca el libro en la lista de intereses
            if (!enSala) return;              // ha salido de la sala: no participa

            if (clave == null) {              //Si el libro no le interesa, no hace nada (no responde al CFP)
                return;
            }
            int maximo = intereses.get(clave); //Coge el precio maximo que esta dispuesto a pagar por el libro
            if (precio <= maximo) {           //El precio no supera su maximo
                ACLMessage propose = cfp.createReply(); //Crea un mensaje de respuesta al CFP
                propose.setPerformative(ACLMessage.PROPOSE); //El comprador propone pujar por el libro
                propose.setProtocol(Protocolo.PROTOCOLO);  //Establecemos el protocolo FIPA_ENGLISH_AUCTION
                propose.setContent(Protocolo.PUJA + ";libro=" + libro + ";precio=" + precio);
                myAgent.send(propose);
                log("[" + sub + "] CFP '" + libro + "' a " + precio + " -> PROPOSE (levanto la mano)");
                actualizar(sub, libro, precio, "He pujado " + precio); //Actualiza la interfaz GUI con el estado de la subasta
            } else {
                // Opcion A: el que no acepta el precio no envia nada
                log("[" + sub + "] CFP '" + libro + "' a " + precio
                        + " -> supera mi maximo, no pujo");
                actualizar(sub, libro, precio, "Retirado (supera mi maximo)");
            }
        }

        private void procesarInform(String sub, String tipo, String libro, String c, String vendedor) {
            boolean interesa = libro != null && buscarClave(libro) != null;
            if (Protocolo.INICIO.equals(tipo)) {
                int salida = Protocolo.campoEntero(c, "precio-salida");
                log("[" + sub + "] INFORM: " + vendedor + " inicia subasta de '" + libro
                        + "' (salida " + salida + ")" + (interesa ? " -> ME INTERESA" : ""));
                if (interesa) actualizar(sub, libro, salida, "Subasta iniciada");
            } else if (Protocolo.FIN.equals(tipo)) {
                String ganador = Protocolo.campo(c, "ganador");
                int precio = Protocolo.campoEntero(c, "precio");
                boolean soyYo = getLocalName().equals(ganador);
                log("[" + sub + "] INFORM: fin de subasta de '" + libro + "', gana " + ganador
                        + " por " + precio + (soyYo ? " -> SOY YO" : ""));
                actualizarSiSigo(sub, libro, precio, soyYo ? "GANADA" : "Perdida (gana " + ganador + ")");
            } else if (Protocolo.DESIERTA.equals(tipo)) {
                log("[" + sub + "] INFORM: la subasta de '" + libro + "' queda desierta");
                actualizarSiSigo(sub, libro, -1, "Desierta"); // Actualiza la GUI solo si el comprador sigue la subasta (le interesa el libro)
            } else if (Protocolo.CANCELADA.equals(tipo)) {
                log("[" + sub + "] INFORM: la subasta de '" + libro + "' se ha cancelado");
                actualizarSiSigo(sub, libro, -1, "Cancelada");
            }
        }

        /** REQUEST del vendedor al ganador: se paga y se confirma con un INFORM. */
        private void pagar(ACLMessage request, String libro, int precio) {
            //createReply() crea un mensaje con los campos de cabecera (sender, receiver, conversation-id, ...) ya rellenados para responder al mensaje recibido
            ACLMessage inform = request.createReply();
            inform.setPerformative(ACLMessage.INFORM);
            inform.setProtocol(Protocolo.PROTOCOLO);
            inform.setContent(Protocolo.PAGO_HECHO + ";libro=" + libro + ";precio=" + precio);
            myAgent.send(inform);
            quitarInteres(libro); // ya lo tiene, deja de interesarle
            log("[" + request.getConversationId() + "] *** COMPRADO '" + libro + "' por "
                    + precio + " *** (INFORM de pago enviado)");
            actualizar(request.getConversationId(), libro, precio, "COMPRADO por " + precio);
        }

        /// Envía un NOT_UNDERSTOOD al vendedor si el mensaje no es de los esperados para que no se quede acumulado en la cola del agente
        private void noEntendido(ACLMessage msg) {
            if (msg.getPerformative() == ACLMessage.NOT_UNDERSTOOD) return;
            ACLMessage r = msg.createReply();
            r.setPerformative(ACLMessage.NOT_UNDERSTOOD);
            myAgent.send(r);
            log("Mensaje no reconocido de " + msg.getSender().getLocalName() + ": NOT_UNDERSTOOD");
        }
    }

    // Subastas que se muestran en la interfaz (las de libros que le interesan)
    private final Set<String> subastasSeguidas = ConcurrentHashMap.newKeySet();

    // Actualiza la GUI con el estado de la subasta (solo si le interesa el libro)
    private void actualizar(String sub, String libro, int precio, String estado) {
        subastasSeguidas.add(sub);
        if (gui != null) gui.actualizarSubasta(sub, libro, precio, estado);
    }
    // Actualiza la GUI solo si el comprador sigue la subasta (le interesa el libro)
    private void actualizarSiSigo(String sub, String libro, int precio, String estado) {
        if (subastasSeguidas.contains(sub)) actualizar(sub, libro, precio, estado);
    }

    public void log(String texto) {
        String linea = Protocolo.hora() + " [" + getLocalName() + "] " + texto;
        System.out.println(linea);
        if (gui != null) gui.log(linea);
    }
}
