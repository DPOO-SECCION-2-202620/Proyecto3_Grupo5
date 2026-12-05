package club.interfaz.personal;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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

public final class PanelTurnosAdmin extends JPanel implements ActionListener
{

    private static final String ASIGNAR = "asignar";
    private static final String APROBAR = "aprobar";

    private final SesionActual sesion;
    private final PlantillaTurnos plantilla;
    private final JLabel resumen = new JLabel();
    private final JLabel resultado = new JLabel();
    private final TablaDeportiva<Turno> turnos = new TablaDeportiva<Turno>("Empleado", "Cargo", "Inicio", "Fin")
    {
        @Override
        protected Object[] crearFila(Turno elemento)
        {
            return new Object[] { elemento.getEmpleado().getEmail(),
                    PresentacionTurnos.cargo(elemento.getEmpleado()),
                    PresentacionDeportiva.fecha(elemento.getInicio()),
                    PresentacionDeportiva.fecha(elemento.getFin()) };
        }
    };
    private final TablaDeportiva<SolicitudCambioTurno> solicitudes = new TablaDeportiva<SolicitudCambioTurno>(
            "Empleado", "Turno original", "Horario solicitado", "Estado")
    {
        @Override
        protected Object[] crearFila(SolicitudCambioTurno solicitud)
        {
            return new Object[] { solicitud.getTurnoAnterior().getEmpleado().getEmail(),
                    PresentacionTurnos.intervalo(solicitud.getTurnoAnterior()),
                    PresentacionTurnos.intervalo(solicitud.getTurnoNuevo()),
                    PresentacionTurnos.estado(solicitud) };
        }
    };
    private final JButton aprobar;

    public PanelTurnosAdmin(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        plantilla = ((Administrador) sesion.getUsuarioActual()).getPlantillaTurnos();
        turnos.accion("Asignar turno", ASIGNAR, this);
        turnos.control(resumen);
        solicitudes.control(new JLabel("Cambios de turno"));
        aprobar = solicitudes.accion("Procesar solicitud", APROBAR, this);
        solicitudes.control(resultado);
        solicitudes.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelTurnosAdmin.this.actualizarAccion();
            }
        });
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, turnos, solicitudes);
        panel.setResizeWeight(0.5);
        add(panel);
        refrescar();
    }

    private void refrescar()
    {
        turnos.cargar(turnosPorInicio());
        solicitudes.cargar(plantilla.getSolicitudes());
        resumen.setText(plantilla.getEntrenadoresDisponibles() + " turnos de entrenadores · "
                + plantilla.getFisioterapeutasDisponibles()
                + " turnos de fisioterapeutas · Cobertura mínima 2 y 1");
        actualizarAccion();
    }

    private void actualizarAccion()
    {
        SolicitudCambioTurno solicitud = solicitudes.seleccion();
        aprobar.setEnabled(solicitud != null && !solicitud.isProcesada());
    }

    private void asignar()
    {
        Selector<Empleado> empleado = new Selector<Empleado>(empleadosActivos())
        {
            @Override
            protected String describir(Empleado e)
            {
                return e.getEmail() + " · " + PresentacionTurnos.cargo(e);
            }
        };
        LocalDateTime hora = LocalDateTime.now().plusHours(1).withMinute(0);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Empleado", empleado);
        FechaHora inicio = formulario.agregarFechaHora("Inicio", hora);
        FechaHora fin = formulario.agregarFechaHora("Fin", hora.plusHours(1));
        while (formulario.aceptar(this, "Asignar turno"))
        {
            try
            {
                sesion.asignarTurno(empleado.requerido("Selecciona un empleado activo."), inicio.valor(),
                        fin.valor());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void aprobar()
    {
        SolicitudCambioTurno solicitud = solicitudes.seleccion();
        int confirmar = JOptionPane.showConfirmDialog(this,
                "¿Aplicar el cambio a " + PresentacionTurnos.intervalo(solicitud.getTurnoNuevo())
                        + "? El club comprobará la cobertura mínima.",
                "Procesar solicitud de turno", JOptionPane.OK_CANCEL_OPTION);
        if (confirmar != JOptionPane.OK_OPTION)
            return;
        try
        {
            sesion.aprobarCambioTurno(solicitud);
            resultado.setText("Solicitud aprobada. Turno actualizado.");
        } catch (IllegalArgumentException | IllegalStateException error)
        {
            resultado.setText(solicitud.isProcesada() ? "Solicitud rechazada." : "Solicitud pendiente.");
            JOptionPane.showMessageDialog(this, error.getMessage(), "Resultado del cambio de turno",
                    JOptionPane.WARNING_MESSAGE);
        } finally
        {
            refrescar();
        }
    }

    private List<Empleado> empleadosActivos()
    {
        List<Empleado> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!usuario.isActivo())
                continue;
            if (usuario instanceof Empleado)
            {
                resultado.add((Empleado) usuario);
            }
        }
        resultado.sort(new Comparator<Empleado>()
        {
            @Override
            public int compare(Empleado primero, Empleado segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private List<Turno> turnosPorInicio()
    {
        List<Turno> resultado = new ArrayList<>();
        for (Turno turno : plantilla.getTurnos())
        {
            resultado.add(turno);
        }
        resultado.sort(new Comparator<Turno>()
        {
            @Override
            public int compare(Turno primero, Turno segundo)
            {
                return primero.getInicio().compareTo(segundo.getInicio());
            }
        });
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (ASIGNAR.equals(comando))
        {
            asignar();
        } else if (APROBAR.equals(comando))
        {
            aprobar();
        }
    }
}
