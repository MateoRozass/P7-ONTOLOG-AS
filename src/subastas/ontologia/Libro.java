package subastas.ontologia;

public class Libro implements jade.content.Concept {

	private String titulo;

	public Libro() {
		titulo = "";
	}

	public void setTitulo(String value) {
		this.titulo = value;
	}

	public String getTitulo() {
		return this.titulo;
	}

}
