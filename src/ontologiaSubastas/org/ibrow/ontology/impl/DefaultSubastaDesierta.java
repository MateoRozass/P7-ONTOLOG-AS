package org.ibrow.ontology.impl;


import org.ibrow.ontology.*;

/**
* Protege name: SubastaDesierta
* @author OntologyBeanGenerator v4.1
* @version 2026/11/26, 22:13:55
*/
public class DefaultSubastaDesierta implements SubastaDesierta {

  private static final long serialVersionUID = 4401131500743116010L;

  private String _internalInstanceName = null;

  public DefaultSubastaDesierta() {
    this._internalInstanceName = "";
  }

  public DefaultSubastaDesierta(String instance_name) {
    this._internalInstanceName = instance_name;
  }

  public String toString() {
    return _internalInstanceName;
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
