package club.interfaz.personal;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.FechaHora;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.SolicitudCambioTurno;
import club.personal.Turno;

public final class PanelMisTurnos extends JPanel {

    private final SesionActual sesion;
    private final TablaDeportiva<Turno> turnos = new TablaDeportiva<>(t -> new Object[] {
            PresentacionDeportiva.fecha(t.getInicio()), PresentacionDeportiva.fecha(t.getFin())
    }, "Inicio del turno", "Fin del turno");
    private final TablaDeportiva<SolicitudCambioTurno> solicitudes = new TablaDeportiva<>(s -> new Object[] {
            PresentacionTurnos.intervalo(s.getTurnoAnterior()), PresentacionTurnos.intervalo(s.getTurnoNuevo()), PresentacionTurnos.estado(s)
    }, "Turno original", "Horario solicitado", "Estado");
    private final JButton solicitar;

    public PanelMisTurnos(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        solicitar = turnos.accion("Solicitar cambio de turno", this::solicitar);
        solicitudes.control(new JLabel("Mis solicitudes"));
        turnos.alSeleccionar(this::actualizarAccion);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, turnos, solicitudes);
        panel.setResizeWeight(0.5);
        add(panel);
        refrescar();
    }

    private void refrescar() {
        turnos.cargar(sesion.consultarMisTurnos());
        solicitudes.cargar(sesion.consultarMisSolicitudesCambio());
        actualizarAccion();
    }

    private void actualizarAccion() {
        Turno turno = turnos.seleccion();
        solicitar.setEnabled(turno != null && sesion.consultarMisSolicitudesCambio().stream()
                .noneMatch(s -> !s.isProcesada() && s.getTurnoAnterior() == turno));
    }

    private void solicitar() {
        Turno turno = turnos.seleccion();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Turno actual", new JLabel(PresentacionTurnos.intervalo(turno)));
        FechaHora inicio = formulario.agregarFechaHora("Nuevo inicio", turno.getInicio());
        FechaHora fin = formulario.agregarFechaHora("Nuevo fin", turno.getFin());
        if (formulario.confirmar(this, "Solicitar cambio de turno",
                () -> sesion.solicitarCambioTurno(turno, inicio.valor(), fin.valor()))) refrescar();
    }
}
