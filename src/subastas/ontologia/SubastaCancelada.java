package subastas.ontologia;

public class SubastaCancelada implements jade.content.Predicate {

	private Libro libro;

	public SubastaCancelada() {
		libro = new Libro();
	}

	public void setLibro(Libro value) {
		this.libro = value;
	}

	public Libro getLibro() {
		return this.libro;
	}

}
