package club.interfaz.graficas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.text.DecimalFormat;
import java.text.NumberFormat;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.title.LegendTitle;
import org.jfree.chart.title.TextTitle;

// Colores y tipografía comunes para que todas las gráficas se vean como un mismo sistema
final class EstiloGraficas {

    // Paleta categórica en orden fijo: el color sigue a la entidad, no a su posición
    static final Color AZUL = new Color(0x257de0);
    static final Color NARANJA = new Color(0xf47230);
    static final Color AGUAMARINA = new Color(0x00b894);
    static final Color AMARILLO = new Color(0xf2a600);

    static final Color FONDO = Color.WHITE;
    static final Color TEXTO = new Color(0x191919);
    static final Color TEXTO_SECUNDARIO = new Color(0x666666);
    static final Color CUADRICULA = new Color(0xE6E6E6);

    static final Font TITULO = new Font("SansSerif", Font.BOLD, 16);
    static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 12);

    static final NumberFormat PESOS = new DecimalFormat("$ #,##0");

    private EstiloGraficas() { }

    static void aplicarBase(JFreeChart grafica, String subtitulo) {
        grafica.setBackgroundPaint(FONDO);
        grafica.setAntiAlias(true);
        TextTitle titulo = grafica.getTitle();
        if (titulo != null) {
            titulo.setFont(TITULO);
            titulo.setPaint(TEXTO);
        }
        if (subtitulo != null) {
            TextTitle sub = new TextTitle(subtitulo, NORMAL);
            sub.setPaint(TEXTO_SECUNDARIO);
            grafica.addSubtitle(sub);
        }
        LegendTitle leyenda = grafica.getLegend();
        if (leyenda != null) {
            leyenda.setItemFont(NORMAL);
            leyenda.setItemPaint(TEXTO);
            leyenda.setFrame(org.jfree.chart.block.BlockBorder.NONE);
            leyenda.setBackgroundPaint(FONDO);
        }
    }

    static void aplicarCategorias(JFreeChart grafica) {
        CategoryPlot plot = grafica.getCategoryPlot();
        plot.setBackgroundPaint(FONDO);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(CUADRICULA);
        plot.setRangeGridlineStroke(new BasicStroke(1f));
        plot.setDomainGridlinesVisible(false);
        plot.getDomainAxis().setTickLabelFont(NORMAL);
        plot.getDomainAxis().setTickLabelPaint(TEXTO_SECUNDARIO);
        plot.getDomainAxis().setLabelFont(NORMAL);
        plot.getRangeAxis().setTickLabelFont(NORMAL);
        plot.getRangeAxis().setTickLabelPaint(TEXTO_SECUNDARIO);
        plot.getRangeAxis().setLabelFont(NORMAL);
        plot.getRangeAxis().setAxisLineVisible(false);
        plot.setNoDataMessage("No hay datos para los filtros seleccionados");
        plot.setNoDataMessageFont(NORMAL);
        if (plot.getRenderer() instanceof BarRenderer) {
            BarRenderer barras = (BarRenderer) plot.getRenderer();
            barras.setBarPainter(new StandardBarPainter());
            barras.setShadowVisible(false);
            barras.setDrawBarOutline(true);
            barras.setDefaultOutlinePaint(FONDO);
            barras.setDefaultOutlineStroke(new BasicStroke(2f));
            barras.setMaximumBarWidth(0.12);
        }
    }

    static void aplicarXY(JFreeChart grafica) {
        XYPlot plot = grafica.getXYPlot();
        plot.setBackgroundPaint(FONDO);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(CUADRICULA);
        plot.setDomainGridlinesVisible(false);
        plot.getDomainAxis().setTickLabelFont(NORMAL);
        plot.getDomainAxis().setTickLabelPaint(TEXTO_SECUNDARIO);
        plot.getRangeAxis().setTickLabelFont(NORMAL);
        plot.getRangeAxis().setTickLabelPaint(TEXTO_SECUNDARIO);
        plot.getRangeAxis().setLabelFont(NORMAL);
        plot.getRangeAxis().setAxisLineVisible(false);
        plot.setNoDataMessage("No hay datos para los filtros seleccionados");
        plot.setNoDataMessageFont(NORMAL);
    }

    static void ejeEntero(CategoryPlot plot) {
        ((NumberAxis) plot.getRangeAxis()).setStandardTickUnits(NumberAxis.createIntegerTickUnits());
    }
}
