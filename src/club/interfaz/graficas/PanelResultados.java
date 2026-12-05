package club.interfaz.graficas;

import java.awt.BasicStroke;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.labels.StandardPieToolTipGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;

import club.competencias.Competencia;
import club.deportes.Deporte;
import club.deportes.Equipo;
import club.reportes.DatosGraficas;
import club.reportes.DatosGraficas.Resultado;
import club.reportes.DatosGraficas.TipoCompetencia;

/** Resultados de temporada · Pastel: victorias, derrotas y empates de un equipo. */
class PanelResultados extends PanelGrafica {

    // Una opción de "Competencia" puede ser todas, una competencia universitaria o los torneos internos
    private static final class FiltroCompetencia {
        final TipoCompetencia tipo;
        final Competencia competencia;
        FiltroCompetencia(TipoCompetencia tipo, Competencia competencia) { this.tipo = tipo; this.competencia = competencia; }
        @Override public boolean equals(Object o) {
            return o instanceof FiltroCompetencia && ((FiltroCompetencia) o).tipo == tipo && ((FiltroCompetencia) o).competencia == competencia;
        }
        @Override public int hashCode() { return tipo.hashCode(); }
    }

    private final JComboBox<Opcion<Deporte>> deporte = combo();
    private final JComboBox<Opcion<Equipo>> equipo = combo();
    private final JComboBox<Opcion<Integer>> temporada = combo();
    private final JComboBox<Opcion<FiltroCompetencia>> competencia = combo();

    PanelResultados() {
        super("Resultados de temporada · Pastel",
                "Distribución de resultados en partidos de competencia con marcador.",
                "Categorías: victorias, derrotas y empates.");
        deporte.addActionListener(e -> recargarSegunDeporte());
        agregarFiltro("Deporte", deporte);
        agregarFiltro("Equipo", equipo);
        agregarFiltro("Temporada", temporada);
        agregarFiltro("Competencia", competencia);
        refrescar();
    }

    @Override
    protected void recargarOpciones() {
        List<Opcion<Deporte>> deportes = new ArrayList<>();
        for (Deporte d : DatosGraficas.deportes(true)) deportes.add(new Opcion<>(d.getNombre(), d));
        reemplazarOpciones(deporte, deportes);
        List<Opcion<Integer>> anios = new ArrayList<>();
        anios.add(new Opcion<>("Todas", null));
        for (Integer anio : DatosGraficas.temporadas()) anios.add(new Opcion<>(String.valueOf(anio), anio));
        reemplazarOpciones(temporada, anios);
        recargarSegunDeporte();
    }

    // Los equipos y las competencias dependen del deporte elegido
    private void recargarSegunDeporte() {
        Deporte elegido = valor(deporte);
        List<Opcion<Equipo>> equipos = new ArrayList<>();
        if (elegido != null) for (Equipo e : DatosGraficas.equipos(elegido)) equipos.add(new Opcion<>(e.getNombre(), e));
        reemplazarOpciones(equipo, equipos);

        List<Opcion<FiltroCompetencia>> opciones = new ArrayList<>();
        opciones.add(new Opcion<>("Todas", new FiltroCompetencia(TipoCompetencia.TODAS, null)));
        for (Competencia c : DatosGraficas.competencias(elegido)) {
            opciones.add(new Opcion<>(c.getNombre(), new FiltroCompetencia(TipoCompetencia.COMPETENCIA_UNIVERSITARIA, c)));
        }
        opciones.add(new Opcion<>("Torneos internos", new FiltroCompetencia(TipoCompetencia.TORNEO_INTERNO, null)));
        reemplazarOpciones(competencia, opciones);
        actualizar();
    }

    @Override
    protected JFreeChart crearGrafica() {
        Equipo elegido = valor(equipo);
        FiltroCompetencia filtro = valor(competencia);
        Map<Resultado, Integer> conteo = elegido == null || filtro == null ? Map.of()
                : DatosGraficas.resultadosEquipo(elegido, valor(temporada), filtro.tipo, filtro.competencia);

        DefaultPieDataset<String> datos = new DefaultPieDataset<>();
        int total = 0;
        for (Map.Entry<Resultado, Integer> e : conteo.entrySet()) {
            if (e.getValue() > 0) datos.setValue(texto(e.getKey()), e.getValue());
            total += e.getValue();
        }
        JFreeChart grafica = ChartFactory.createPieChart(null, datos, true, true, false);
        EstiloGraficas.aplicarBase(grafica, elegido == null ? null
                : elegido.getNombre() + " · " + total + (total == 1 ? " partido con marcador" : " partidos con marcador"));

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) grafica.getPlot();
        plot.setBackgroundPaint(EstiloGraficas.FONDO);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setSectionPaint(texto(Resultado.VICTORIA), EstiloGraficas.AZUL);
        plot.setSectionPaint(texto(Resultado.DERROTA), EstiloGraficas.NARANJA);
        plot.setSectionPaint(texto(Resultado.EMPATE), EstiloGraficas.AGUAMARINA);
        plot.setDefaultSectionOutlinePaint(EstiloGraficas.FONDO);
        plot.setDefaultSectionOutlineStroke(new BasicStroke(2f));
        plot.setLabelFont(EstiloGraficas.NORMAL);
        plot.setLabelBackgroundPaint(EstiloGraficas.FONDO);
        plot.setLabelOutlinePaint(null);
        plot.setLabelShadowPaint(null);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})",
                new DecimalFormat("0"), new DecimalFormat("0%")));
        plot.setToolTipGenerator(new StandardPieToolTipGenerator("{0}: {1} partidos ({2})"));
        plot.setNoDataMessage(elegido == null ? "Seleccione un equipo" : "No hay partidos con marcador para los filtros seleccionados");
        plot.setNoDataMessageFont(EstiloGraficas.NORMAL);
        return grafica;
    }

    private static String texto(Resultado resultado) {
        switch (resultado) {
            case VICTORIA: return "Victorias";
            case DERROTA: return "Derrotas";
            default: return "Empates";
        }
    }
}
