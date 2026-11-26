package subastas.ontologia;

public class SubastaIniciada implements jade.content.Predicate {

	private Libro libro;
	private int precioSalida;
	private int incremento;

	public SubastaIniciada() {
		libro = new Libro();
		precioSalida = 0;
		incremento = 0;
	}

	public void setLibro(Libro value) {
		this.libro = value;
	}

	public Libro getLibro() {
		return this.libro;
	}

	public void setPrecioSalida(int value) {
		this.precioSalida = value;
	}

	public int getPrecioSalida() {
		return this.precioSalida;
	}

	public void setIncremento(int value) {
		this.incremento = value;
	}

	public int getIncremento() {
		return this.incremento;
	}

}
