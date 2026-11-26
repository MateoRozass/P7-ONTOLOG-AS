package org.ibrow.ontology.impl;


import org.ibrow.ontology.*;

/**
* Protege name: Pagar
* @author OntologyBeanGenerator v4.1
* @version 2026/11/26, 22:13:55
*/
public class DefaultPagar implements Pagar {

  private static final long serialVersionUID = 4401131500743116010L;

  private String _internalInstanceName = null;

  public DefaultPagar() {
    this._internalInstanceName = "";
  }

  public DefaultPagar(String instance_name) {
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
