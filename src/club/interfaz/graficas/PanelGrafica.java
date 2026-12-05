package club.interfaz.graficas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

/**
 * Base de cada gráfica, con la distribución del mockup de "Reportes del club": título, descripción,
 * una fila de filtros (etiqueta arriba y selector abajo), el espacio de la gráfica y una nota al pie.
 * Cada vez que cambia un filtro, la gráfica se vuelve a construir con los datos actuales del sistema.
 */
abstract class PanelGrafica extends JPanel {

    private final JPanel filtros = new JPanel(new GridLayout(1, 0, 16, 0));
    private final ChartPanel espacioGrafica = new ChartPanel(null);

    PanelGrafica(String titulo, String descripcion, String nota) {
        super(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel encabezado = new JPanel();
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.setOpaque(false);
        encabezado.add(texto(titulo, EstiloGraficas.TITULO, EstiloGraficas.TEXTO));
        encabezado.add(javax.swing.Box.createVerticalStrut(4));
        encabezado.add(texto(descripcion, EstiloGraficas.NORMAL, EstiloGraficas.TEXTO_SECUNDARIO));
        encabezado.add(javax.swing.Box.createVerticalStrut(12));
        filtros.setOpaque(false);
        filtros.setAlignmentX(LEFT_ALIGNMENT);
        encabezado.add(filtros);

        espacioGrafica.setBackground(Color.WHITE);
        espacioGrafica.setBorder(BorderFactory.createLineBorder(EstiloGraficas.CUADRICULA));
        espacioGrafica.setMouseWheelEnabled(true);

        add(encabezado, BorderLayout.NORTH);
        add(espacioGrafica, BorderLayout.CENTER);
        add(texto(nota, EstiloGraficas.NORMAL, EstiloGraficas.TEXTO_SECUNDARIO), BorderLayout.SOUTH);
    }

    /** Construye la gráfica con los filtros seleccionados. */
    protected abstract JFreeChart crearGrafica();

    /** Vuelve a cargar las opciones de los filtros (deportes, equipos...) por si el sistema cambió. */
    protected void recargarOpciones() { }

    void actualizar() {
        espacioGrafica.setChart(crearGrafica());
    }

    void refrescar() {
        recargarOpciones();
        actualizar();
    }

    protected void agregarFiltro(String etiqueta, JComponent control) {
        JPanel celda = new JPanel(new BorderLayout(0, 4));
        celda.setOpaque(false);
        celda.add(texto(etiqueta, EstiloGraficas.NORMAL, EstiloGraficas.TEXTO_SECUNDARIO), BorderLayout.NORTH);
        celda.add(control, BorderLayout.CENTER);
        filtros.add(celda);
    }

    protected <T> JComboBox<Opcion<T>> combo() {
        JComboBox<Opcion<T>> combo = new JComboBox<>();
        combo.setFont(EstiloGraficas.NORMAL);
        combo.addActionListener(e -> actualizar());
        return combo;
    }

    /** Cambia las opciones de un combo sin disparar actualizaciones intermedias y conserva la selección si sigue existiendo. */
    protected <T> void reemplazarOpciones(JComboBox<Opcion<T>> combo, List<Opcion<T>> opciones) {
        Object seleccionado = combo.getSelectedItem();
        ActionListener[] oyentes = combo.getActionListeners();
        for (ActionListener o : oyentes) combo.removeActionListener(o);
        combo.setModel(new DefaultComboBoxModel<>(new Vector<>(opciones)));
        if (seleccionado != null && opciones.contains(seleccionado)) combo.setSelectedItem(seleccionado);
        for (ActionListener o : oyentes) combo.addActionListener(o);
    }

    @SuppressWarnings("unchecked")
    protected static <T> T valor(JComboBox<Opcion<T>> combo) {
        Object o = combo.getSelectedItem();
        return o == null ? null : ((Opcion<T>) o).valor;
    }

    protected JSpinner selectorFecha(LocalDate inicial) {
        Date fecha = Date.from(inicial.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner selector = new JSpinner(new SpinnerDateModel(fecha, null, null, java.util.Calendar.DAY_OF_MONTH));
        selector.setEditor(new JSpinner.DateEditor(selector, "yyyy-MM-dd"));
        selector.setFont(EstiloGraficas.NORMAL);
        selector.addChangeListener(e -> actualizar());
        return selector;
    }

    protected static LocalDate fecha(JSpinner selector) {
        return ((Date) selector.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static JLabel texto(String contenido, java.awt.Font fuente, Color color) {
        JLabel etiqueta = new JLabel(contenido);
        etiqueta.setFont(fuente);
        etiqueta.setForeground(color);
        etiqueta.setAlignmentX(LEFT_ALIGNMENT);
        return etiqueta;
    }
}
