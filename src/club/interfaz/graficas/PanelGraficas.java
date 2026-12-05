package club.interfaz.graficas;

import java.awt.Component;
import java.awt.Dimension;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import club.persistencia.CentralPersistencia;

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

    /** Permite ver las gráficas por separado mientras se integran a la ventana del administrador. */
    public static void main(String[] args) {
        // Solo carga los datos de persistencia; no los vuelve a guardar al cerrar
        CentralPersistencia.getPersistenciaClub(CentralPersistencia.JSON).cargarClub();
        SwingUtilities.invokeLater(() -> {
            JFrame ventana = new JFrame("Club Deportivo Séneca · Reportes del club");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            ventana.setContentPane(new PanelGraficas());
            ventana.setMinimumSize(new Dimension(1000, 680));
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }
}
