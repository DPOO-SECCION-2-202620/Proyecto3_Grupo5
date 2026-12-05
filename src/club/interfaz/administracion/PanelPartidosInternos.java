package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;

import javax.swing.JPanel;

import club.acceso.SesionActual;
import club.deportes.Equipo;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.partidos.PartidoInterno;

final class PanelPartidosInternos extends JPanel {

    private final SesionActual sesion;
    private final TablaDeportiva<PartidoInterno> partidos = new TablaDeportiva<>(p -> new Object[] {
            PresentacionDeportiva.fecha(p.getFecha()), p.getDeporte().getNombre(), p.getEquipoLocal().getNombre(),
            p.getEquipoVisitante().getNombre(), p.getEquipoLocal().getCategoria(), p.getEntrenador().getEmail()
    }, "Fecha y hora", "Deporte", "Equipo local", "Equipo visitante", "Categoría", "Entrenador");

    PanelPartidosInternos(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        partidos.accion("Programar partido interno", this::programar);
        add(partidos);
        refrescar();
    }

    void refrescar() {
        partidos.cargar(sesion.consultarPartidosAdministrativos().stream().filter(PartidoInterno.class::isInstance)
                .map(PartidoInterno.class::cast).sorted(Comparator.comparing(PartidoInterno::getFecha)).toList());
    }

    private void programar() {
        if (DialogoProgramarPartido.mostrar(this, "Programar partido interno", new ArrayList<>(Equipo.getEquiposRegistrados().values()),
                (local, visitante) -> local.getDeporte() == visitante.getDeporte() && local.getCategoria() == visitante.getCategoria(),
                sesion::programarPartidoInterno)) refrescar();
    }
}
