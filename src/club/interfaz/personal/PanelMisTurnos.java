package club.interfaz.personal;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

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

public final class PanelMisTurnos extends JPanel implements ActionListener
{

    private static final String SOLICITAR = "solicitar";

    private final SesionActual sesion;
    private final TablaDeportiva<Turno> turnos = new TablaDeportiva<Turno>("Inicio del turno", "Fin del turno")
    {
        @Override
        protected Object[] crearFila(Turno elemento)
        {
            return new Object[] { PresentacionDeportiva.fecha(elemento.getInicio()),
                    PresentacionDeportiva.fecha(elemento.getFin()) };
        }
    };
    private final TablaDeportiva<SolicitudCambioTurno> solicitudes = new TablaDeportiva<SolicitudCambioTurno>(
            "Turno original", "Horario solicitado", "Estado")
    {
        @Override
        protected Object[] crearFila(SolicitudCambioTurno solicitud)
        {
            return new Object[] { PresentacionTurnos.intervalo(solicitud.getTurnoAnterior()),
                    PresentacionTurnos.intervalo(solicitud.getTurnoNuevo()),
                    PresentacionTurnos.estado(solicitud) };
        }
    };
    private final JButton solicitar;

    public PanelMisTurnos(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        solicitar = turnos.accion("Solicitar cambio de turno", SOLICITAR, this);
        solicitudes.control(new JLabel("Mis solicitudes"));
        turnos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelMisTurnos.this.actualizarAccion();
            }
        });
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, turnos, solicitudes);
        panel.setResizeWeight(0.5);
        add(panel);
        refrescar();
    }

    private void refrescar()
    {
        turnos.cargar(sesion.consultarMisTurnos());
        solicitudes.cargar(sesion.consultarMisSolicitudesCambio());
        actualizarAccion();
    }

    private void actualizarAccion()
    {
        Turno turno = turnos.seleccion();
        solicitar.setEnabled(turno != null && puedeSolicitarCambio(turno));
    }

    private void solicitar()
    {
        Turno turno = turnos.seleccion();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Turno actual", new JLabel(PresentacionTurnos.intervalo(turno)));
        FechaHora inicio = formulario.agregarFechaHora("Nuevo inicio", turno.getInicio());
        FechaHora fin = formulario.agregarFechaHora("Nuevo fin", turno.getFin());
        while (formulario.aceptar(this, "Solicitar cambio de turno"))
        {
            try
            {
                sesion.solicitarCambioTurno(turno, inicio.valor(), fin.valor());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private boolean puedeSolicitarCambio(Turno turno)
    {
        for (SolicitudCambioTurno solicitudCambioTurno : sesion.consultarMisSolicitudesCambio())
        {
            if (!solicitudCambioTurno.isProcesada() && solicitudCambioTurno.getTurnoAnterior() == turno)
                return false;
        }
        return true;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (SOLICITAR.equals(comando))
        {
            solicitar();
        }
    }
}
