package subastas.ontologia;

public class Pagar implements jade.content.AgentAction {

	private Libro libro;
	private int precio;

	public Pagar() {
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
