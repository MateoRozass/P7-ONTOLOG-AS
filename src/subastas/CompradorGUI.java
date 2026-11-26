package subastas;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Interfaz del comprador: libros de interes (con su maximo), entrar/salir de la
 * sala y estado de cada subasta en la que participa.
 */
public class CompradorGUI extends JFrame {

    private final CompradorAgent agente;
    private final DefaultTableModel modeloIntereses;
    private final DefaultTableModel modeloSubastas;
    private final Map<String, Integer> filaDe = new HashMap<>(); // id subasta -> fila
    private final JTextArea areaLog = new JTextArea();
    private final JButton botonSala = new JButton();
    private final JLabel etiquetaSala = new JLabel();

    public CompradorGUI(CompradorAgent agente) {
        super("Comprador: " + agente.getLocalName());
        this.agente = agente;

        // --- Libros de interes ---
        modeloIntereses = new DefaultTableModel(new String[]{"Libro", "Maximo (privado)"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tablaIntereses = new JTable(modeloIntereses);
        JTextField campoLibro = new JTextField(12);
        JTextField campoMaximo = new JTextField(5);
        JButton botonAnadir = new JButton("Anadir / cambiar");
        JButton botonQuitar = new JButton("Quitar seleccionado");

        botonAnadir.addActionListener(e -> {
            try {
                String libro = campoLibro.getText().trim();
                int max = Integer.parseInt(campoMaximo.getText().trim());
                if (libro.isEmpty() || max <= 0) throw new NumberFormatException();
                agente.anadirInteres(libro, max);
                agente.log("Ahora me interesa '" + libro + "' (maximo " + max + ")");
                campoLibro.setText("");
                campoMaximo.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Introduce un titulo y un maximo entero positivo",
                        "Datos no validos", JOptionPane.ERROR_MESSAGE);
            }
        });
        botonQuitar.addActionListener(e -> {
            int fila = tablaIntereses.getSelectedRow();
            if (fila >= 0) {
                String libro = (String) modeloIntereses.getValueAt(fila, 0);
                agente.quitarInteres(libro);
                agente.log("Ya no me interesa '" + libro + "'");
            }
        });

        JPanel formulario = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formulario.add(new JLabel("Libro:"));
        formulario.add(campoLibro);
        formulario.add(new JLabel("Maximo:"));
        formulario.add(campoMaximo);
        formulario.add(botonAnadir);
        formulario.add(botonQuitar);

        JPanel panelIntereses = new JPanel(new BorderLayout());
        panelIntereses.setBorder(BorderFactory.createTitledBorder("Libros que quiero comprar"));
        panelIntereses.add(formulario, BorderLayout.NORTH);
        panelIntereses.add(new JScrollPane(tablaIntereses), BorderLayout.CENTER);

        // --- Sala ---
        JPanel panelSala = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelSala.add(etiquetaSala);
        panelSala.add(botonSala);
        //IMPORTANTISIMO que se ejecute en el hilo del agente, no en el de Swing,
        // para eso se crea un nuevo comportamiento que se ejecuta en el hilo del agente
        botonSala.addActionListener(e -> agente.pedirCambioSala(!agente.isEnSala()));

        // --- Subastas ---
        modeloSubastas = new DefaultTableModel(new String[]{
                "Subasta", "Libro", "Precio actual", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane scrollSubastas = new JScrollPane(new JTable(modeloSubastas));
        scrollSubastas.setBorder(BorderFactory.createTitledBorder("Mis subastas"));

        // --- Log ---
        areaLog.setEditable(false);
        areaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollLog = new JScrollPane(areaLog);
        scrollLog.setBorder(BorderFactory.createTitledBorder("Registro"));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(panelSala, BorderLayout.NORTH);
        arriba.add(panelIntereses, BorderLayout.CENTER);

        JSplitPane abajo = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollSubastas, scrollLog);
        abajo.setResizeWeight(0.4);
        JSplitPane todo = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        todo.setResizeWeight(0.35);
        getContentPane().add(todo);

        actualizarIntereses(agente.getIntereses());
        actualizarSala(agente.isEnSala());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                agente.doDelete();
            }
        });
        setSize(700, 650);
        setLocationByPlatform(true);
        setVisible(true);
    }

    public void actualizarIntereses(Map<String, Integer> intereses) {
        final Map<String, Integer> copia = new TreeMap<>(intereses);
        SwingUtilities.invokeLater(() -> {
            modeloIntereses.setRowCount(0);
            for (Map.Entry<String, Integer> e : copia.entrySet()) {
                modeloIntereses.addRow(new Object[]{e.getKey(), e.getValue()});
            }
        });
    }

    public void actualizarSala(boolean enSala) {
        SwingUtilities.invokeLater(() -> {
            etiquetaSala.setText(enSala ? "Estoy EN la sala de subastas" : "Estoy FUERA de la sala");
            etiquetaSala.setForeground(enSala ? new Color(0, 128, 0) : Color.RED);
            botonSala.setText(enSala ? "Salir de la sala" : "Entrar en la sala");
        });
    }

    /** precio = -1 para no cambiar el precio mostrado. */
    public void actualizarSubasta(String id, String libro, int precio, String estado) {
        SwingUtilities.invokeLater(() -> {
            Integer i = filaDe.get(id);
            if (i == null) {
                filaDe.put(id, modeloSubastas.getRowCount());
                modeloSubastas.addRow(new Object[]{id, libro, precio < 0 ? "-" : precio, estado});
            } else {
                if (precio >= 0) modeloSubastas.setValueAt(precio, i, 2);
                modeloSubastas.setValueAt(estado, i, 3);
            }
        });
    }

    public void log(String linea) {
        SwingUtilities.invokeLater(() -> {
            areaLog.append(linea + "\n");
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }
}
