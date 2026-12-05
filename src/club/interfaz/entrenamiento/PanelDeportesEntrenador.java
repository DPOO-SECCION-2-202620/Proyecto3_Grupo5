package club.interfaz.entrenamiento;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;

public final class PanelDeportesEntrenador extends JTabbedPane {

    public PanelDeportesEntrenador(SesionActual sesion) {
        addTab("Entrenamientos", new PanelEntrenamientos(sesion));
        addTab("Partidos y estadísticas", new PanelPartidosEntrenador(sesion));
        addTab("Disponibilidad de equipos", new PanelDisponibilidad(sesion));
    }
}
