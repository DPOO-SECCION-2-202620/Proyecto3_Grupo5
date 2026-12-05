package club.interfaz.deportes;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;

public final class PanelDeportesSocio extends JTabbedPane {

    public PanelDeportesSocio(SesionActual sesion) {
        addTab("Equipos", new PanelEquiposSocio(sesion));
        addTab("Academias", new PanelAcademias(sesion));
        addTab("Reservas y práctica", new PanelReservasPracticas(sesion));
        addTab("Actividad deportiva", new PanelActividadSocio(sesion));
    }
}
