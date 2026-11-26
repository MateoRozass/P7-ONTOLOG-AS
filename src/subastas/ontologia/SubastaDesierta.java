package subastas.ontologia;

public class SubastaDesierta implements jade.content.Predicate {

	private Libro libro;

	public SubastaDesierta() {
		libro = new Libro();
	}

	public void setLibro(Libro value) {
		this.libro = value;
	}

	public Libro getLibro() {
		return this.libro;
	}

}
