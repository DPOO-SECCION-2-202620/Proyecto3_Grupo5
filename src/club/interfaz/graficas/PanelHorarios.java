package club.interfaz.graficas;

import java.awt.Color;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JSpinner;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.annotations.XYTextAnnotation;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.axis.SymbolAxis;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.LookupPaintScale;
import org.jfree.chart.renderer.xy.XYBlockRenderer;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.xy.DefaultXYZDataset;

import club.deportes.Deporte;
import club.reportes.DatosGraficas;
import club.reportes.DatosGraficas.TipoActividad;

/**
 * Horarios · Mapa de calor (gráfica complementaria): en qué días y horas se concentran las reservas,
 * los entrenamientos y los partidos. Ayuda a decidir turnos del personal y horarios de la cafetería.
 */
class PanelHorarios extends PanelGrafica {

    private static final String[] DIAS = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
    private static final int PRIMERA_HORA = 6, ULTIMA_HORA = 22;
    // Rampa secuencial de un solo tono: más oscuro = más actividad
    private static final Color[] RAMPA = {new Color(0xcce3fd), new Color(0x84b9f3), new Color(0x338ced),
        new Color(0x1b64be), new Color(0x0e3d7e)};
    private static final Color SIN_ACTIVIDAD = new Color(0xF3F4F6);

    private final JComboBox<Opcion<Deporte>> deporte = combo();
    private final JComboBox<Opcion<TipoActividad>> actividad = combo();
    private final JSpinner desde = selectorFecha(LocalDate.now().minusDays(60));
    private final JSpinner hasta = selectorFecha(LocalDate.now().plusDays(30));

    PanelHorarios() {
        super("Horarios de mayor actividad · Mapa de calor",
                "Días y horas en que se concentran las reservas, los entrenamientos y los partidos del club.",
                "Número de actividades que inician en cada franja horaria. Más oscuro indica más actividad.");
        List<Opcion<TipoActividad>> tipos = new ArrayList<>();
        for (TipoActividad t : TipoActividad.values()) tipos.add(new Opcion<>(t.toString(), t));
        reemplazarOpciones(actividad, tipos);
        agregarFiltro("Deporte o disciplina", deporte);
        agregarFiltro("Actividad", actividad);
        agregarFiltro("Desde", desde);
        agregarFiltro("Hasta", hasta);
        refrescar();
    }

    @Override
    protected void recargarOpciones() {
        List<Opcion<Deporte>> deportes = new ArrayList<>();
        deportes.add(new Opcion<>("Todos", null));
        for (Deporte d : DatosGraficas.deportes(false)) deportes.add(new Opcion<>(d.getNombre(), d));
        reemplazarOpciones(deporte, deportes);
    }

    @Override
    protected JFreeChart crearGrafica() {
        TipoActividad tipo = valor(actividad);
        int[][] conteo = DatosGraficas.actividadPorHorario(valor(deporte), tipo == null ? TipoActividad.TODAS : tipo,
                fecha(desde), fecha(hasta));

        int horas = ULTIMA_HORA - PRIMERA_HORA + 1, maximo = 0, total = 0;
        double[] x = new double[7 * horas], y = new double[7 * horas], z = new double[7 * horas];
        int i = 0;
        for (int dia = 0; dia < 7; dia++) {
            for (int hora = PRIMERA_HORA; hora <= ULTIMA_HORA; hora++) {
                x[i] = hora;
                y[i] = 6 - dia; // el lunes queda arriba
                z[i] = conteo[dia][hora];
                maximo = Math.max(maximo, conteo[dia][hora]);
                total += conteo[dia][hora];
                i++;
            }
        }
        DefaultXYZDataset datos = new DefaultXYZDataset();
        datos.addSeries("Actividades", new double[][] {x, y, z});

        NumberAxis ejeHoras = new NumberAxis("Hora de inicio");
        ejeHoras.setRange(PRIMERA_HORA - 0.5, ULTIMA_HORA + 0.5);
        ejeHoras.setTickUnit(new NumberTickUnit(1, new java.text.DecimalFormat("00':00'")));
        ejeHoras.setVerticalTickLabels(true);
        String[] diasInvertidos = new String[7];
        for (int d = 0; d < 7; d++) diasInvertidos[6 - d] = DIAS[d];
        SymbolAxis ejeDias = new SymbolAxis(null, diasInvertidos);
        ejeDias.setGridBandsVisible(false);

        XYBlockRenderer bloques = new XYBlockRenderer();
        bloques.setPaintScale(escala(maximo));
        XYPlot plot = new XYPlot(datos, ejeHoras, ejeDias, bloques);
        // Cifra en cada franja con actividad: el color solo no basta para leer el valor
        for (int k = 0; k < z.length; k++) {
            if (z[k] == 0) continue;
            XYTextAnnotation cifra = new XYTextAnnotation(String.valueOf((int) z[k]), x[k], y[k]);
            cifra.setFont(new Font("SansSerif", Font.PLAIN, 11));
            cifra.setTextAnchor(TextAnchor.CENTER);
            cifra.setPaint(z[k] > maximo / 2.0 ? Color.WHITE : EstiloGraficas.TEXTO);
            plot.addAnnotation(cifra);
        }

        JFreeChart grafica = new JFreeChart(null, JFreeChart.DEFAULT_TITLE_FONT, plot, false);
        EstiloGraficas.aplicarBase(grafica, total == 0 ? "Sin actividades entre " + fecha(desde) + " y " + fecha(hasta)
                : total + " actividades entre " + fecha(desde) + " y " + fecha(hasta) + " · máximo por franja: " + maximo);
        EstiloGraficas.aplicarXY(grafica);
        plot.setRangeGridlinesVisible(false);
        plot.getDomainAxis().setLabelFont(EstiloGraficas.NORMAL);
        return grafica;
    }

    // Cinco tonos de azul repartidos entre 1 y el máximo; 0 queda casi del color del fondo
    private static LookupPaintScale escala(int maximo) {
        LookupPaintScale escala = new LookupPaintScale(0, Math.max(maximo, 1) + 1, SIN_ACTIVIDAD);
        escala.add(0, SIN_ACTIVIDAD);
        if (maximo == 0) return escala;
        double paso = maximo / (double) RAMPA.length;
        for (int k = 0; k < RAMPA.length; k++) escala.add(Math.max(0.5, k * paso + 0.0001), RAMPA[k]);
        return escala;
    }

    @SuppressWarnings("unused")
    private static List<String> dias() { return Arrays.asList(DIAS); }
}
