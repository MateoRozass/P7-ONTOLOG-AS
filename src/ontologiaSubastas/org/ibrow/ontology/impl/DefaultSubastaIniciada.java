package org.ibrow.ontology.impl;


import org.ibrow.ontology.*;

/**
* Protege name: SubastaIniciada
* @author OntologyBeanGenerator v4.1
* @version 2026/11/26, 22:13:55
*/
public class DefaultSubastaIniciada implements SubastaIniciada {

  private static final long serialVersionUID = 4401131500743116010L;

  private String _internalInstanceName = null;

  public DefaultSubastaIniciada() {
    this._internalInstanceName = "";
  }

  public DefaultSubastaIniciada(String instance_name) {
    this._internalInstanceName = instance_name;
  }

  public String toString() {
    return _internalInstanceName;
  }

   /**
   * Protege name: incremento
   */
   private int incremento;
   public void setIncremento(int value) { 
    this.incremento=value;
   }
   public int getIncremento() {
     return this.incremento;
   }

   /**
   * Protege name: precioSalida
   */
   private int precioSalida;
   public void setPrecioSalida(int value) { 
    this.precioSalida=value;
   }
   public int getPrecioSalida() {
     return this.precioSalida;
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
