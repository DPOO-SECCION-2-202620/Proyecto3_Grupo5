package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.Inscripciones.InscripcionAcademia;
import club.acceso.SesionActual;
import club.deportes.DeporteIndividual;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;

final class PanelAcademias extends JPanel implements ActionListener
{

    private static final String INSCRIBIR = "inscribir";

    private final SesionActual sesion;
    private final Selector<DeporteIndividual> disciplina;
    private final TablaDeportiva<InscripcionAcademia> academias = new TablaDeportiva<InscripcionAcademia>(
            "Mi academia", "Nivel", "Puntaje ELO")
    {
        @Override
        protected Object[] crearFila(InscripcionAcademia inscripcion)
        {
            return new Object[] { inscripcion.getDeporte().getNombre(), inscripcion.getNivel(),
                    inscripcion.getElo() };
        }
    };

    private static final class Puesto
    {
        private final int posicion;
        private final InscripcionAcademia inscripcion;

        private Puesto(int posicion, InscripcionAcademia inscripcion)
        {
            this.posicion = posicion;
            this.inscripcion = inscripcion;
        }

        public int posicion()
        {
            return posicion;
        }

        public InscripcionAcademia inscripcion()
        {
            return inscripcion;
        }

        @Override
        public boolean equals(Object otro)
        {
            if (!(otro instanceof Puesto))
                return false;
            Puesto opcion = (Puesto) otro;
            return java.util.Objects.equals(posicion, opcion.posicion)
                    && java.util.Objects.equals(inscripcion, opcion.inscripcion);
        }

        @Override
        public int hashCode()
        {
            return java.util.Objects.hash(posicion, inscripcion);
        }
    }

    private final TablaDeportiva<Puesto> ranking = new TablaDeportiva<Puesto>("Puesto", "Jugador", "Nivel",
            "Puntaje ELO")
    {
        @Override
        protected Object[] crearFila(Puesto elemento)
        {
            return new Object[] { elemento.posicion(), elemento.inscripcion().getSocio().getEmail(),
                    elemento.inscripcion().getNivel(), elemento.inscripcion().getElo() };
        }
    };

    PanelAcademias(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        disciplina = new Selector<DeporteIndividual>(disciplinas())
        {
            @Override
            protected String describir(DeporteIndividual elemento)
            {
                return elemento.getNombre();
            }
        };
        disciplina.getAccessibleContext().setAccessibleName("Disciplina del ranking");
        disciplina.addActionListener(this);
        academias.accion("Inscribirme en una academia", INSCRIBIR, this);
        ranking.control(new javax.swing.JLabel("Ranking de la disciplina"));
        ranking.control(disciplina);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, academias, ranking);
        panel.setResizeWeight(0.4);
        add(panel);
        refrescar();
    }

    private List<DeporteIndividual> disciplinas()
    {
        List<DeporteIndividual> resultado = new ArrayList<>();
        for (DeporteIndividual deporteIndividual : sesion.consultarDeportesIndividualesDisponibles())
        {
            resultado.add(deporteIndividual);
        }
        resultado.sort(new Comparator<DeporteIndividual>()
        {
            @Override
            public int compare(DeporteIndividual primero, DeporteIndividual segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private void refrescar()
    {
        academias.cargar(inscripcionesDelSocio());
        cargarRanking();
    }

    private void cargarRanking()
    {
        DeporteIndividual elegida = disciplina.valor();
        if (elegida == null)
        {
            ranking.cargar(List.of());
            return;
        }
        List<Socio> socios = elegida.getRanking(RepositorioUsuarios.getRepositorioUsuarios().size());
        List<Puesto> puestos = new java.util.ArrayList<>();
        for (int i = 0; i < socios.size(); i++)
            puestos.add(new Puesto(i + 1, InscripcionAcademia.buscar(socios.get(i), elegida)));
        ranking.cargar(puestos);
    }

    private void inscribir()
    {
        Selector<DeporteIndividual> deporte = new Selector<DeporteIndividual>(disciplinas())
        {
            @Override
            protected String describir(DeporteIndividual elemento)
            {
                return elemento.getNombre();
            }
        };
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Disciplina", deporte);
        while (formulario.aceptar(this, "Inscribirme en una academia"))
        {
            try
            {
                sesion.inscribirEnDeporteIndividual(deporte.requerido("Selecciona una disciplina."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            {
                disciplina.setSelectedItem(deporte.valor());
                refrescar();
            }
            break;
        }
    }

    private List<InscripcionAcademia> inscripcionesDelSocio()
    {
        List<InscripcionAcademia> resultado = new ArrayList<>();
        for (InscripcionAcademia inscripcionAcademia : InscripcionAcademia.getInscripciones())
        {
            if (inscripcionAcademia.getSocio() == sesion.getUsuarioActual())
            {
                resultado.add(inscripcionAcademia);
            }
        }
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == disciplina)
        {
            cargarRanking();
            return;
        }
        String comando = evento.getActionCommand();
        if (INSCRIBIR.equals(comando))
        {
            inscribir();
        }
    }
}
