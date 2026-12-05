package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import club.acceso.SesionActual;
import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.usuarios.Socio;

final class PanelDisponibilidad extends JPanel {

    PanelDisponibilidad(SesionActual sesion) {
        super(new BorderLayout());
        Selector<Equipo> equipo = new Selector<>(Equipo.getEquiposRegistrados().values().stream()
                .filter(Equipo::isActivo).filter(e -> e.getDeporte() instanceof DeporteConjunto)
                .sorted(Comparator.comparing(Equipo::getNombre)).toList(),
                e -> e.getNombre() + " · " + e.getDeporte().getNombre() + " · " + e.getCategoria());
        TablaDeportiva<Socio> noDisponibles = new TablaDeportiva<>(s -> new Object[] {
                s.getEmail(), s.getMotivoSuspension() == null ? "Suspensión deportiva" : s.getMotivoSuspension(),
                s.getSuspensionRestante()
        }, "Jugador no habilitado", "Motivo", "Partidos pendientes");
        JLabel estado = new JLabel();
        noDisponibles.control(new JLabel("Equipo"));
        noDisponibles.control(equipo);
        noDisponibles.control(estado);
        Runnable consultar = () -> {
            Equipo elegido = equipo.valor();
            if (elegido == null) {
                noDisponibles.cargar(List.of());
                estado.setText("No hay equipos activos");
                return;
            }
            int minimo = ((DeporteConjunto) elegido.getDeporte()).getMinimoJugadores();
            estado.setText(elegido.getJugadoresHabilitados().size() + " habilitados · Mínimo " + minimo
                    + " · " + (sesion.puedeDisputarPartido(elegido) ? "Puede jugar" : "No alcanza el mínimo"));
            noDisponibles.cargar(sesion.consultarJugadoresNoDisponibles(elegido));
        };
        equipo.addActionListener(e -> consultar.run());
        consultar.run();
        add(noDisponibles);
    }
}
