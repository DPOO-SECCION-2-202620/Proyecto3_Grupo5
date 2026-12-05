package club.interfaz.administracion;

import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import club.acceso.SesionActual;

public final class PanelAdministracionDeportiva extends JTabbedPane
{

    public PanelAdministracionDeportiva(SesionActual sesion)
    {
        PanelEquiposAdmin equipos = new PanelEquiposAdmin(sesion);
        PanelCompetencias competencias = new PanelCompetencias(sesion);
        PanelPartidosInternos partidos = new PanelPartidosInternos(sesion);
        PanelSocios socios = new PanelSocios(sesion);
        addTab("Equipos", equipos);
        addTab("Competencias", competencias);
        addTab("Partidos internos", partidos);
        addTab("Socios", socios);
        addChangeListener(new ChangeListener()
        {
            @Override
            public void stateChanged(ChangeEvent e)
            {
                switch (getSelectedIndex())
                {
                case 0:
                    equipos.refrescar();
                    break;
                case 1:
                    competencias.refrescar();
                    break;
                case 2:
                    partidos.refrescar();
                    break;
                case 3:
                    socios.refrescar();
                    break;
                default:
                    break;
                }
            }
        });
    }
}
