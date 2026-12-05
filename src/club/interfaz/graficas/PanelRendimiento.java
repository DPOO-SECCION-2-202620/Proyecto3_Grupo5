package club.interfaz.graficas;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.labels.StandardCategoryToolTipGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import club.deportes.Deporte;
import club.deportes.Equipo;
import club.reportes.DatosGraficas;
import club.reportes.DatosGraficas.TipoCompetencia;

/** Rendimiento · Barras: compara una estadística de desempeño entre los jugadores de un equipo. */
class PanelRendimiento extends PanelGrafica {

    private final JComboBox<Opcion<Deporte>> deporte = combo();
    private final JComboBox<Opcion<Equipo>> equipo = combo();
    private final JComboBox<Opcion<String>> estadistica = combo();
    private final JComboBox<Opcion<TipoCompetencia>> tipoPartido = combo();

    PanelRendimiento() {
        super("Rendimiento por jugador · Barras",
                "Comparación de una estadística de desempeño entre los jugadores de un equipo.",
                "Suma de la estadística en los partidos registrados del equipo.");
        reemplazarOpciones(tipoPartido, List.of(
                new Opcion<>("Todos", TipoCompetencia.TODAS),
                new Opcion<>("Partidos internos", TipoCompetencia.PARTIDO_INTERNO),
                new Opcion<>("Competencias universitarias", TipoCompetencia.COMPETENCIA_UNIVERSITARIA)));
        deporte.addActionListener(e -> recargarSegunDeporte());
        agregarFiltro("Deporte", deporte);
        agregarFiltro("Equipo", equipo);
        agregarFiltro("Estadística", estadistica);
        agregarFiltro("Tipo de partido", tipoPartido);
        refrescar();
    }

    @Override
    protected void recargarOpciones() {
        List<Opcion<Deporte>> deportes = new ArrayList<>();
        for (Deporte d : DatosGraficas.deportes(true)) deportes.add(new Opcion<>(d.getNombre(), d));
        reemplazarOpciones(deporte, deportes);
        recargarSegunDeporte();
    }

    // Cada deporte tiene sus equipos y registra estadísticas distintas (goles, puntos, aces...)
    private void recargarSegunDeporte() {
        Deporte elegido = valor(deporte);
        List<Opcion<Equipo>> equipos = new ArrayList<>();
        List<Opcion<String>> medidas = new ArrayList<>();
        if (elegido != null) {
            for (Equipo e : DatosGraficas.equipos(elegido)) equipos.add(new Opcion<>(e.getNombre(), e));
            for (String m : DatosGraficas.estadisticasDisponibles(elegido)) medidas.add(new Opcion<>(m, m));
        }
        reemplazarOpciones(equipo, equipos);
        reemplazarOpciones(estadistica, medidas);
        actualizar();
    }

    @Override
    protected JFreeChart crearGrafica() {
        Equipo elegido = valor(equipo);
        String medida = valor(estadistica);
        Map<String, Double> valores = DatosGraficas.estadisticaPorJugador(elegido, medida, valor(tipoPartido));

        DefaultCategoryDataset datos = new DefaultCategoryDataset();
        double total = 0;
        for (Map.Entry<String, Double> e : valores.entrySet()) {
            datos.addValue(e.getValue(), medida, nombreCorto(e.getKey()));
            total += e.getValue();
        }
        JFreeChart grafica = ChartFactory.createBarChart(null, null, medida, datos,
                PlotOrientation.HORIZONTAL, false, true, false);
        EstiloGraficas.aplicarBase(grafica, elegido == null || medida == null ? null
                : medida + " · " + elegido.getNombre() + " · " + valores.size() + " jugadores · total del equipo: " + Math.round(total));
        EstiloGraficas.aplicarCategorias(grafica);
        CategoryPlot plot = grafica.getCategoryPlot();
        EstiloGraficas.ejeEntero(plot);
        BarRenderer barras = (BarRenderer) plot.getRenderer();
        barras.setSeriesPaint(0, EstiloGraficas.AZUL);
        barras.setMaximumBarWidth(0.06);
        barras.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0")));
        barras.setDefaultItemLabelsVisible(true);
        barras.setDefaultItemLabelFont(EstiloGraficas.NORMAL);
        barras.setDefaultItemLabelPaint(EstiloGraficas.TEXTO);
        barras.setDefaultToolTipGenerator(new StandardCategoryToolTipGenerator("{1}: {2}", new DecimalFormat("0")));
        if (valores.isEmpty() || total == 0) {
            plot.setDataset(new DefaultCategoryDataset());
            plot.setNoDataMessage(elegido == null ? "Seleccione un equipo"
                    : valores.isEmpty() ? "El equipo no tiene jugadores en la nómina"
                    : "Ningún jugador registra " + medida.toLowerCase() + " con los filtros seleccionados");
        }
        return grafica;
    }

    // Muestra la parte del correo antes de la @ para que las etiquetas no ocupen tanto
    private static String nombreCorto(String correo) {
        int arroba = correo.indexOf('@');
        return arroba > 0 ? correo.substring(0, arroba) : correo;
    }
}
