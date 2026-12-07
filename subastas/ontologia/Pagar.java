package subastas.ontologia;



/**
* Protege name: Pagar
* @author OntologyBeanGenerator v4.1
* @version 2026/12/7, 13:39:51
*/
public interface Pagar extends jade.content.AgentAction {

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
