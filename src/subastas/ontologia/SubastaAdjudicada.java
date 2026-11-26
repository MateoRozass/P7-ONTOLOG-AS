package subastas.ontologia;

public class SubastaAdjudicada implements jade.content.Predicate {

	private Libro libro;
	private String ganador;
	private int precio;

	public SubastaAdjudicada() {
		libro = new Libro();
		ganador = "";
		precio = 0;
	}

	public void setLibro(Libro value) {
		this.libro = value;
	}

	public Libro getLibro() {
		return this.libro;
	}

	public void setGanador(String value) {
		this.ganador = value;
	}

	public String getGanador() {
		return this.ganador;
	}

	public void setPrecio(int value) {
		this.precio = value;
	}

	public int getPrecio() {
		return this.precio;
	}

}
