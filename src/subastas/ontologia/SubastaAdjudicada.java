package subastas.ontologia;



/**
* Protege name: SubastaAdjudicada
* @author OntologyBeanGenerator v4.1
* @version 2026/11/26, 22:49:13
*/
public interface SubastaAdjudicada extends jade.content.Predicate {

   /**
   * Protege name: precio
   */
   public void setPrecio(int value);
   public int getPrecio();

   /**
   * Protege name: ganador
   */
   public void setGanador(String value);
   public String getGanador();

   /**
   * Protege name: libro
   */
   public void setLibro(Libro value);
   public Libro getLibro();

}
