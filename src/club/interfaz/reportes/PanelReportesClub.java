package club.interfaz.reportes;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.interfaz.graficas.PanelGraficas;

public final class PanelReportesClub extends JTabbedPane {

    private final PanelGraficas graficas = new PanelGraficas();
    private final PanelConsultasDeportivas consultas;

    public PanelReportesClub(SesionActual sesion) {
        consultas = new PanelConsultasDeportivas(sesion);
        addTab("Gráficas", graficas);
        addTab("Consultas detalladas", consultas);
        addChangeListener(e -> refrescar());
    }

    public void refrescar() {
        if (getSelectedComponent() == graficas) graficas.refrescar();
        else consultas.refrescar();
    }
}
