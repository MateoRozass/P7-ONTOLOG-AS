package subastas.ontologia.impl;


import subastas.ontologia.*;

/**
* Protege name: PujaRechazada
* @author OntologyBeanGenerator v4.1
* @version 2026/12/7, 13:39:51
*/
public class DefaultPujaRechazada implements PujaRechazada {

  private static final long serialVersionUID = -5995569235347538446L;

  private String _internalInstanceName = null;

  public DefaultPujaRechazada() {
    this._internalInstanceName = "";
  }

  public DefaultPujaRechazada(String instance_name) {
    this._internalInstanceName = instance_name;
  }

  public String toString() {
    return _internalInstanceName;
  }

   /**
   * Protege name: precio
   */
   private int precio;
   public void setPrecio(int value) { 
    this.precio=value;
   }
   public int getPrecio() {
     return this.precio;
   }

   /**
   * Protege name: libro
   */
   private Libro libro;
   public void setLibro(Libro value) { 
    this.libro=value;
   }
   public Libro getLibro() {
     return this.libro;
   }

}
