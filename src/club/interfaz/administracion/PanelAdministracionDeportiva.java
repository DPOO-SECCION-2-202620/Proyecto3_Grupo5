package club.interfaz.administracion;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;

public final class PanelAdministracionDeportiva extends JTabbedPane {

    public PanelAdministracionDeportiva(SesionActual sesion) {
        PanelEquiposAdmin equipos = new PanelEquiposAdmin(sesion);
        PanelCompetencias competencias = new PanelCompetencias(sesion);
        PanelPartidosInternos partidos = new PanelPartidosInternos(sesion);
        PanelSocios socios = new PanelSocios(sesion);
        addTab("Equipos", equipos);
        addTab("Competencias", competencias);
        addTab("Partidos internos", partidos);
        addTab("Socios", socios);
        addChangeListener(e -> {
            switch (getSelectedIndex()) {
                case 0 -> equipos.refrescar();
                case 1 -> competencias.refrescar();
                case 2 -> partidos.refrescar();
                case 3 -> socios.refrescar();
                default -> { }
            }
        });
    }
}
