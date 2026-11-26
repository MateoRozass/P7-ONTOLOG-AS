package subastas;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * Interfaz del vendedor: poner libros a la venta y seguir todas las subastas.
 * Todo lo que toca componentes Swing se hace en el hilo de Swing (invokeLater).
 */
public class VendedorGUI extends JFrame {

    private final VendedorAgent agente;
    private final DefaultTableModel modelo;
    private final Map<String, Integer> filaDe = new HashMap<>(); // id subasta -> fila
    private final JTextArea areaLog = new JTextArea();

    public VendedorGUI(VendedorAgent agente) {
        super("Vendedor: " + agente.getLocalName());
        this.agente = agente;

        // --- Formulario para nueva subasta ---
        JTextField campoLibro = new JTextField(14);
        JTextField campoPrecio = new JTextField("20", 5);
        JTextField campoIncremento = new JTextField("5", 5);
        JButton botonSubastar = new JButton("Subastar");

        JPanel formulario = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formulario.setBorder(BorderFactory.createTitledBorder("Nueva subasta"));
        formulario.add(new JLabel("Libro:"));
        formulario.add(campoLibro);
        formulario.add(new JLabel("Precio salida:"));
        formulario.add(campoPrecio);
        formulario.add(new JLabel("Incremento:"));
        formulario.add(campoIncremento);
        formulario.add(botonSubastar);

        botonSubastar.addActionListener(e -> {
            try {
                String libro = campoLibro.getText().trim();
                int precio = Integer.parseInt(campoPrecio.getText().trim());
                int incremento = Integer.parseInt(campoIncremento.getText().trim());
                if (libro.isEmpty() || precio <= 0 || incremento <= 0) throw new NumberFormatException();
                //IMPORTANTISIMO que se ejecute en el hilo del agente, no en el de Swing,
                // para eso se crea un nuevo comportamiento que se ejecuta en el hilo del agente
                agente.pedirNuevaSubasta(libro, precio, incremento);
                campoLibro.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this,
                        "Introduce un titulo y numeros enteros positivos", "Datos no validos",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        // --- Tabla de subastas ---
        modelo = new DefaultTableModel(new String[]{
                "Subasta", "Libro", "Precio", "Ronda", "Va ganando", "Pujas ronda", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabla = new JTable(modelo);
        JButton botonCancelar = new JButton("Cancelar subasta seleccionada");
        botonCancelar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            //IMPORTANTISIMO que se ejecute en el hilo del agente, no en el de Swing,
            // para eso se crea un nuevo comportamiento que se ejecuta en el hilo del agente
            if (fila >= 0) agente.pedirCancelar((String) modelo.getValueAt(fila, 0));
        });

        JPanel panelTabla = new JPanel(new BorderLayout());
        panelTabla.setBorder(BorderFactory.createTitledBorder("Subastas"));
        panelTabla.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panelTabla.add(botonCancelar, BorderLayout.SOUTH);

        // --- Log ---
        areaLog.setEditable(false);
        areaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollLog = new JScrollPane(areaLog);
        scrollLog.setBorder(BorderFactory.createTitledBorder("Registro"));

        JSplitPane centro = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelTabla, scrollLog);
        centro.setResizeWeight(0.5);

        getContentPane().add(formulario, BorderLayout.NORTH);
        getContentPane().add(centro, BorderLayout.CENTER);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                agente.doDelete(); // cerrar la ventana elimina el agente
            }
        });
        setSize(900, 550);
        setLocationByPlatform(true);
        setVisible(true);
    }

    /** Actualiza (o anade) la fila de una subasta. */
    public void actualizar(SubastaBehaviour s) {
        // Se copian los datos aqui, en el hilo del agente, y se pintan en el de Swing
        final Object[] fila = {s.getId(), s.getLibro(), s.getPrecio(), s.getRonda(),
                s.getLider(), s.getNumPujas(), s.getTextoEstado()};
        SwingUtilities.invokeLater(() -> {
            Integer i = filaDe.get((String) fila[0]);
            if (i == null) {
                filaDe.put((String) fila[0], modelo.getRowCount());
                modelo.addRow(fila);
            } else {
                for (int c = 0; c < fila.length; c++) modelo.setValueAt(fila[c], i, c);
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
