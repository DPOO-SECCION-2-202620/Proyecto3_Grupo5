package club.interfaz.graficas;

import java.awt.BasicStroke;
import java.awt.geom.Ellipse2D;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;
import javax.swing.JSpinner;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.DateAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.time.Day;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import club.deportes.Deporte;
import club.deportes.Equipo;
import club.reportes.DatosGraficas;

/** Asistencia · Líneas: evolución semanal de la asistencia del equipo a los entrenamientos. */
class PanelAsistencia extends PanelGrafica {

    private final JComboBox<Opcion<Deporte>> deporte = combo();
    private final JComboBox<Opcion<Equipo>> equipo = combo();
    private final JComboBox<Opcion<Integer>> semanas = combo();
    private final JSpinner hasta = selectorFecha(LocalDate.now());

    PanelAsistencia() {
        super("Asistencia a entrenamientos · Líneas",
                "Evolución de la asistencia del equipo a los entrenamientos durante varias semanas.",
                "Llegar tarde cuenta como asistencia. Las sesiones antiguas sin equipo se estiman con la nómina actual.");
        reemplazarOpciones(semanas, List.of(new Opcion<>("4 semanas", 4), new Opcion<>("8 semanas", 8),
                new Opcion<>("12 semanas", 12), new Opcion<>("16 semanas", 16)));
        semanas.setSelectedIndex(1);
        deporte.addActionListener(e -> recargarEquipos());
        agregarFiltro("Deporte", deporte);
        agregarFiltro("Equipo", equipo);
        agregarFiltro("Periodo", semanas);
        agregarFiltro("Hasta", hasta);
        refrescar();
    }

    @Override
    protected void recargarOpciones() {
        List<Opcion<Deporte>> deportes = new ArrayList<>();
        for (Deporte d : DatosGraficas.deportes(true)) deportes.add(new Opcion<>(d.getNombre(), d));
        reemplazarOpciones(deporte, deportes);
        recargarEquipos();
    }

    private void recargarEquipos() {
        List<Opcion<Equipo>> equipos = new ArrayList<>();
        Deporte elegido = valor(deporte);
        if (elegido != null) for (Equipo e : DatosGraficas.equipos(elegido)) equipos.add(new Opcion<>(e.getNombre(), e));
        reemplazarOpciones(equipo, equipos);
        actualizar();
    }

    @Override
    protected JFreeChart crearGrafica() {
        Equipo elegido = valor(equipo);
        Integer numeroSemanas = valor(semanas);
        Map<LocalDate, Double> serie = DatosGraficas.asistenciaSemanal(elegido, fecha(hasta),
                numeroSemanas == null ? 8 : numeroSemanas);

        TimeSeries asistencia = new TimeSeries("Asistencia");
        int conDatos = 0;
        for (Map.Entry<LocalDate, Double> e : serie.entrySet()) {
            asistencia.add(new Day(aFecha(e.getKey())), e.getValue());
            if (e.getValue() != null) conDatos++;
        }
        TimeSeriesCollection datos = new TimeSeriesCollection();
        if (conDatos > 0) datos.addSeries(asistencia);

        JFreeChart grafica = ChartFactory.createTimeSeriesChart(null, null, "% de asistencia", datos, false, true, false);
        EstiloGraficas.aplicarBase(grafica, elegido == null ? null
                : elegido.getNombre() + " · " + conDatos + " de " + serie.size() + " semanas con registros");
        EstiloGraficas.aplicarXY(grafica);

        XYPlot plot = grafica.getXYPlot();
        NumberAxis eje = (NumberAxis) plot.getRangeAxis();
        eje.setRange(0, 105);
        eje.setTickUnit(new NumberTickUnit(20));
        DateAxis fechas = (DateAxis) plot.getDomainAxis();
        fechas.setDateFormatOverride(new SimpleDateFormat("dd MMM", new java.util.Locale("es")));
        if (!serie.isEmpty()) {
            LocalDate primera = serie.keySet().iterator().next();
            fechas.setRange(aFecha(primera.minusDays(3)), aFecha(fecha(hasta).plusDays(3)));
        }
        if (elegido == null) plot.setNoDataMessage("Seleccione un equipo");
        else if (conDatos == 0) plot.setNoDataMessage("Sin registros de asistencia para estos filtros");

        XYLineAndShapeRenderer linea = new XYLineAndShapeRenderer(true, true);
        linea.setSeriesPaint(0, EstiloGraficas.AZUL);
        linea.setSeriesStroke(0, new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        linea.setSeriesShape(0, new Ellipse2D.Double(-4, -4, 8, 8));
        linea.setDefaultToolTipGenerator(new StandardXYToolTipGenerator("Semana del {1}: {2} %",
                new SimpleDateFormat("dd MMM yyyy", new java.util.Locale("es")), new java.text.DecimalFormat("0")));
        plot.setRenderer(linea);
        return grafica;
    }

    private static Date aFecha(LocalDate dia) {
        return Date.from(dia.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
