package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JPanel;

import club.acceso.SesionActual;
import club.deportes.Equipo;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.partidos.Partido;
import club.partidos.PartidoInterno;

final class PanelPartidosInternos extends JPanel implements ActionListener
{

    private static final String PROGRAMAR = "programar";

    private final SesionActual sesion;
    private final TablaDeportiva<PartidoInterno> partidos = new TablaDeportiva<PartidoInterno>("Fecha y hora",
            "Deporte", "Equipo local", "Equipo visitante", "Categoría", "Entrenador")
    {
        @Override
        protected Object[] crearFila(PartidoInterno partido)
        {
            return new Object[] { PresentacionDeportiva.fecha(partido.getFecha()),
                    partido.getDeporte().getNombre(), partido.getEquipoLocal().getNombre(),
                    partido.getEquipoVisitante().getNombre(), partido.getEquipoLocal().getCategoria(),
                    partido.getEntrenador().getEmail() };
        }
    };

    PanelPartidosInternos(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        partidos.accion("Programar partido interno", PROGRAMAR, this);
        add(partidos);
        refrescar();
    }

    void refrescar()
    {
        partidos.cargar(partidosInternos());
    }

    private void programar()
    {
        if (DialogoProgramarPartido.mostrar(this, "Programar partido interno",
                new ArrayList<>(Equipo.getEquiposRegistrados().values()), sesion, null))
            refrescar();
    }

    private List<PartidoInterno> partidosInternos()
    {
        List<PartidoInterno> resultado = new ArrayList<>();
        for (Partido partido : sesion.consultarPartidosAdministrativos())
        {
            if (partido instanceof PartidoInterno)
            {
                resultado.add((PartidoInterno) partido);
            }
        }
        resultado.sort(new Comparator<PartidoInterno>()
        {
            @Override
            public int compare(PartidoInterno primero, PartidoInterno segundo)
            {
                return primero.getFecha().compareTo(segundo.getFecha());
            }
        });
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (PROGRAMAR.equals(comando))
        {
            programar();
        }
    }
}
