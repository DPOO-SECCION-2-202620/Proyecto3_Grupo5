package club.interfaz.graficas;

import java.awt.Component;

import javax.swing.JTabbedPane;

import club.interfaz.AplicacionSwing;

/**
 * Pantalla "Reportes del club" del administrador: una pestaña por gráfica. Se agrega a la ventana del
 * administrador como cualquier panel ({@code contenido.add(new PanelGraficas())}) y, al ser un
 * JTabbedPane, se le pueden sumar otras pestañas, p. ej. {@code addTab("Consultas detalladas", panel)}.
 */
public class PanelGraficas extends JTabbedPane {

    public PanelGraficas() {
        setFont(EstiloGraficas.NORMAL);
        addTab("Resultados · Pastel", new PanelResultados());
        addTab("Rendimiento · Barras", new PanelRendimiento());
        addTab("Asistencia · Líneas", new PanelAsistencia());
        addTab("Horarios · Mapa de calor", new PanelHorarios());
        // Al entrar a una pestaña se recalcula con la información actual del sistema
        addChangeListener(e -> refrescar());
    }

    /** Vuelve a calcular la gráfica visible, por ejemplo después de registrar un partido o una reserva. */
    public void refrescar() {
        Component visible = getSelectedComponent();
        if (visible instanceof PanelGrafica) ((PanelGrafica) visible).refrescar();
    }

    /** Mantiene el punto de entrada anterior con el mismo inicio de sesión de la aplicación. */
    public static void main(String[] args) {
        AplicacionSwing.main(args);
    }
}
