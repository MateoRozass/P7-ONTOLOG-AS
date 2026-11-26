package subastas.ontologia;

import jade.content.onto.*;
import jade.content.schema.*;

/**
 * Ontologia de la subasta de libros.
 *
 * Esta clase y los beans de este paquete tienen el mismo formato que los que genera el
 * OntologyBeanGenerator de Protege. Cuando se genere la ontologia desde Protege, los
 * ficheros generados sustituyen a estos.
 *
 *   Concept     : Libro
 *   AgentAction : Pujar, Pagar
 *   Predicate   : SubastaIniciada, SubastaAdjudicada, SubastaDesierta,
 *                 SubastaCancelada, PagoRealizado
 */
public class OntologiaSubastas extends jade.content.onto.Ontology {

	public static final String ONTOLOGY_NAME = "OntologiaSubastas";

	// Instancia singleton de la ontologia
	private static Ontology theInstance = new OntologiaSubastas();

	public static Ontology getInstance() {
		return theInstance;
	}

	// Vocabulario
	public static final String LIBRO = "Libro";
	public static final String LIBRO_TITULO = "titulo";

	public static final String PUJAR = "Pujar";
	public static final String PUJAR_LIBRO = "libro";
	public static final String PUJAR_PRECIO = "precio";

	public static final String PAGAR = "Pagar";
	public static final String PAGAR_LIBRO = "libro";
	public static final String PAGAR_PRECIO = "precio";

	public static final String SUBASTAINICIADA = "SubastaIniciada";
	public static final String SUBASTAINICIADA_LIBRO = "libro";
	public static final String SUBASTAINICIADA_PRECIOSALIDA = "precioSalida";
	public static final String SUBASTAINICIADA_INCREMENTO = "incremento";

	public static final String SUBASTAADJUDICADA = "SubastaAdjudicada";
	public static final String SUBASTAADJUDICADA_LIBRO = "libro";
	public static final String SUBASTAADJUDICADA_GANADOR = "ganador";
	public static final String SUBASTAADJUDICADA_PRECIO = "precio";

	public static final String SUBASTADESIERTA = "SubastaDesierta";
	public static final String SUBASTADESIERTA_LIBRO = "libro";

	public static final String SUBASTACANCELADA = "SubastaCancelada";
	public static final String SUBASTACANCELADA_LIBRO = "libro";

	public static final String PAGOREALIZADO = "PagoRealizado";
	public static final String PAGOREALIZADO_LIBRO = "libro";
	public static final String PAGOREALIZADO_PRECIO = "precio";

	private OntologiaSubastas() {
		super(ONTOLOGY_NAME, BasicOntology.getInstance());
		try {

			// Conceptos
			ConceptSchema libroSchema = new ConceptSchema(LIBRO);
			add(libroSchema, Libro.class);

			// Acciones
			AgentActionSchema pujarSchema = new AgentActionSchema(PUJAR);
			add(pujarSchema, Pujar.class);
			AgentActionSchema pagarSchema = new AgentActionSchema(PAGAR);
			add(pagarSchema, Pagar.class);

			// Predicados
			PredicateSchema subastaIniciadaSchema = new PredicateSchema(SUBASTAINICIADA);
			add(subastaIniciadaSchema, SubastaIniciada.class);
			PredicateSchema subastaAdjudicadaSchema = new PredicateSchema(SUBASTAADJUDICADA);
			add(subastaAdjudicadaSchema, SubastaAdjudicada.class);
			PredicateSchema subastaDesiertaSchema = new PredicateSchema(SUBASTADESIERTA);
			add(subastaDesiertaSchema, SubastaDesierta.class);
			PredicateSchema subastaCanceladaSchema = new PredicateSchema(SUBASTACANCELADA);
			add(subastaCanceladaSchema, SubastaCancelada.class);
			PredicateSchema pagoRealizadoSchema = new PredicateSchema(PAGOREALIZADO);
			add(pagoRealizadoSchema, PagoRealizado.class);

			// Anadir slots
			libroSchema.add(LIBRO_TITULO, (PrimitiveSchema) getSchema(BasicOntology.STRING), ObjectSchema.MANDATORY);

			pujarSchema.add(PUJAR_LIBRO, libroSchema, ObjectSchema.MANDATORY);
			pujarSchema.add(PUJAR_PRECIO, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

			pagarSchema.add(PAGAR_LIBRO, libroSchema, ObjectSchema.MANDATORY);
			pagarSchema.add(PAGAR_PRECIO, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

			subastaIniciadaSchema.add(SUBASTAINICIADA_LIBRO, libroSchema, ObjectSchema.MANDATORY);
			subastaIniciadaSchema.add(SUBASTAINICIADA_PRECIOSALIDA, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
			subastaIniciadaSchema.add(SUBASTAINICIADA_INCREMENTO, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

			subastaAdjudicadaSchema.add(SUBASTAADJUDICADA_LIBRO, libroSchema, ObjectSchema.MANDATORY);
			subastaAdjudicadaSchema.add(SUBASTAADJUDICADA_GANADOR, (PrimitiveSchema) getSchema(BasicOntology.STRING), ObjectSchema.MANDATORY);
			subastaAdjudicadaSchema.add(SUBASTAADJUDICADA_PRECIO, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

			subastaDesiertaSchema.add(SUBASTADESIERTA_LIBRO, libroSchema, ObjectSchema.MANDATORY);

			subastaCanceladaSchema.add(SUBASTACANCELADA_LIBRO, libroSchema, ObjectSchema.MANDATORY);

			pagoRealizadoSchema.add(PAGOREALIZADO_LIBRO, libroSchema, ObjectSchema.MANDATORY);
			pagoRealizadoSchema.add(PAGOREALIZADO_PRECIO, (PrimitiveSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

		} catch (java.lang.Exception e) {
			e.printStackTrace();
		}
	}
}
