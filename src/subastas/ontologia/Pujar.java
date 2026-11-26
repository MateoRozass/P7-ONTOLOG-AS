package subastas.ontologia;



/**
* Protege name: Pujar
* @author OntologyBeanGenerator v4.1
* @version 2026/11/26, 22:49:13
*/
public interface Pujar extends jade.content.AgentAction {

   /**
   * Protege name: precio
   */
   public void setPrecio(int value);
   public int getPrecio();

   /**
   * Protege name: libro
   */
   public void setLibro(Libro value);
   public Libro getLibro();

}
