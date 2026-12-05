package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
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

final class PanelDisponibilidad extends JPanel
{

    PanelDisponibilidad(SesionActual sesion)
    {
        super(new BorderLayout());
        Selector<Equipo> equipo = new Selector<Equipo>(equiposDisponibles())
        {
            @Override
            protected String describir(Equipo e)
            {
                return e.getNombre() + " · " + e.getDeporte().getNombre() + " · " + e.getCategoria();
            }
        };
        TablaDeportiva<Socio> noDisponibles = new TablaDeportiva<Socio>("Jugador no habilitado", "Motivo",
                "Partidos pendientes")
        {
            @Override
            protected Object[] crearFila(Socio socio)
            {
                return new Object[] { socio.getEmail(),
                        socio.getMotivoSuspension() == null ? "Suspensión deportiva" : socio.getMotivoSuspension(),
                        socio.getSuspensionRestante() };
            }
        };
        JLabel estado = new JLabel();
        noDisponibles.control(new JLabel("Equipo"));
        noDisponibles.control(equipo);
        noDisponibles.control(estado);
        class ConsultarListener implements ActionListener
        {
            public void consultar()
            {
                Equipo elegido = equipo.valor();
                if (elegido == null)
                {
                    noDisponibles.cargar(List.of());
                    estado.setText("No hay equipos activos");
                    return;
                }
                int minimo = ((DeporteConjunto) elegido.getDeporte()).getMinimoJugadores();
                estado.setText(elegido.getJugadoresHabilitados().size() + " habilitados · Mínimo " + minimo + " · "
                        + (sesion.puedeDisputarPartido(elegido) ? "Puede jugar" : "No alcanza el mínimo"));
                noDisponibles.cargar(sesion.consultarJugadoresNoDisponibles(elegido));
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                consultar();
            }
        }
        ConsultarListener alConsultar = new ConsultarListener();
        equipo.addActionListener(alConsultar);
        alConsultar.consultar();
        add(noDisponibles);
    }

    private List<Equipo> equiposDisponibles()
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            if (!equipo.isActivo())
                continue;
            if (equipo.getDeporte() instanceof DeporteConjunto)
            {
                resultado.add(equipo);
            }
        }
        resultado.sort(new Comparator<Equipo>()
        {
            @Override
            public int compare(Equipo primero, Equipo segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }
}
