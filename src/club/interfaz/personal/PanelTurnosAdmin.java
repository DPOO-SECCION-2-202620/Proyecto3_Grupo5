package club.interfaz.personal;

import java.awt.BorderLayout;
import java.time.LocalDateTime;
import java.util.Comparator;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.FechaHora;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.Empleado;
import club.personal.PlantillaTurnos;
import club.personal.SolicitudCambioTurno;
import club.personal.Turno;
import club.usuarios.Administrador;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Usuario;

public final class PanelTurnosAdmin extends JPanel {

    private final SesionActual sesion;
    private final PlantillaTurnos plantilla;
    private final JLabel resumen = new JLabel();
    private final JLabel resultado = new JLabel();
    private final TablaDeportiva<Turno> turnos = new TablaDeportiva<>(t -> new Object[] {
            t.getEmpleado().getEmail(), PresentacionTurnos.cargo(t.getEmpleado()),
            PresentacionDeportiva.fecha(t.getInicio()), PresentacionDeportiva.fecha(t.getFin())
    }, "Empleado", "Cargo", "Inicio", "Fin");
    private final TablaDeportiva<SolicitudCambioTurno> solicitudes = new TablaDeportiva<>(s -> new Object[] {
            s.getTurnoAnterior().getEmpleado().getEmail(), PresentacionTurnos.intervalo(s.getTurnoAnterior()),
            PresentacionTurnos.intervalo(s.getTurnoNuevo()), PresentacionTurnos.estado(s)
    }, "Empleado", "Turno original", "Horario solicitado", "Estado");
    private final JButton aprobar;

    public PanelTurnosAdmin(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        plantilla = ((Administrador) sesion.getUsuarioActual()).getPlantillaTurnos();
        turnos.accion("Asignar turno", this::asignar);
        turnos.control(resumen);
        solicitudes.control(new JLabel("Cambios de turno"));
        aprobar = solicitudes.accion("Procesar solicitud", this::aprobar);
        solicitudes.control(resultado);
        solicitudes.alSeleccionar(this::actualizarAccion);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, turnos, solicitudes);
        panel.setResizeWeight(0.5);
        add(panel);
        refrescar();
    }

    private void refrescar() {
        turnos.cargar(plantilla.getTurnos().stream().sorted(Comparator.comparing(Turno::getInicio)).toList());
        solicitudes.cargar(plantilla.getSolicitudes());
        resumen.setText(plantilla.getEntrenadoresDisponibles() + " turnos de entrenadores · "
                + plantilla.getFisioterapeutasDisponibles() + " turnos de fisioterapeutas · Cobertura mínima 2 y 1");
        actualizarAccion();
    }

    private void actualizarAccion() {
        SolicitudCambioTurno solicitud = solicitudes.seleccion();
        aprobar.setEnabled(solicitud != null && !solicitud.isProcesada());
    }

    private void asignar() {
        Selector<Empleado> empleado = new Selector<>(RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(Usuario::isActivo).filter(Empleado.class::isInstance).map(Empleado.class::cast)
                .sorted(Comparator.comparing(Usuario::getEmail)).toList(),
                e -> e.getEmail() + " · " + PresentacionTurnos.cargo(e));
        LocalDateTime hora = LocalDateTime.now().plusHours(1).withMinute(0);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Empleado", empleado);
        FechaHora inicio = formulario.agregarFechaHora("Inicio", hora);
        FechaHora fin = formulario.agregarFechaHora("Fin", hora.plusHours(1));
        if (formulario.confirmar(this, "Asignar turno", () -> sesion.asignarTurno(
                empleado.requerido("Selecciona un empleado activo."), inicio.valor(), fin.valor()))) refrescar();
    }

    private void aprobar() {
        SolicitudCambioTurno solicitud = solicitudes.seleccion();
        int confirmar = JOptionPane.showConfirmDialog(this,
                "¿Aplicar el cambio a " + PresentacionTurnos.intervalo(solicitud.getTurnoNuevo())
                        + "? El club comprobará la cobertura mínima.",
                "Procesar solicitud de turno", JOptionPane.OK_CANCEL_OPTION);
        if (confirmar != JOptionPane.OK_OPTION) return;
        try {
            sesion.aprobarCambioTurno(solicitud);
            resultado.setText("Solicitud aprobada. Turno actualizado.");
        } catch (IllegalArgumentException | IllegalStateException error) {
            resultado.setText(solicitud.isProcesada() ? "Solicitud rechazada." : "Solicitud pendiente.");
            JOptionPane.showMessageDialog(this, error.getMessage(), "Resultado del cambio de turno", JOptionPane.WARNING_MESSAGE);
        } finally {
            refrescar();
        }
    }
}
