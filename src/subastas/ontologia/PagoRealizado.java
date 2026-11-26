package subastas.ontologia;

public class PagoRealizado implements jade.content.Predicate {

	private Libro libro;
	private int precio;

	public PagoRealizado() {
		libro = new Libro();
		precio = 0;
	}

	public void setLibro(Libro value) {
		this.libro = value;
	}

	public Libro getLibro() {
		return this.libro;
	}

	public void setPrecio(int value) {
		this.precio = value;
	}

	public int getPrecio() {
		return this.precio;
	}

}
