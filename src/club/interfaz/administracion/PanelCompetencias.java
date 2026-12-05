package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.competencias.Competencia;
import club.competencias.PartidoCompetencia;
import club.deportes.Categoria;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;

final class PanelCompetencias extends JPanel implements ActionListener
{

    private static final String INSCRIBIR = "inscribir";
    private static final String PROGRAMAR = "programar";

    private final SesionActual sesion;
    private final TablaDeportiva<Competencia> competencias = new TablaDeportiva<Competencia>("Competencia",
            "Organizador", "Temporada", "Deporte", "Formato", "Categorías", "Mínimo habilitados")
    {
        @Override
        protected Object[] crearFila(Competencia elemento)
        {
            return new Object[] { elemento.getNombre(), elemento.getEntidadOrganizadora(),
                    elemento.getAnio() + " · " + elemento.getTemporada(), elemento.getDeporte().getNombre(),
                    elemento.getFormato(), nombresCategorias(elemento), elemento.getMinimoJugadores() };
        }
    };
    private final TablaDeportiva<Equipo> equipos = new TablaDeportiva<Equipo>("Equipo inscrito", "Categoría",
            "Puntos", "Estado")
    {
        @Override
        protected Object[] crearFila(Equipo equipo)
        {
            return new Object[] { equipo.getNombre(), equipo.getCategoria(),
                    competencias.seleccion().getPuntos(equipo), equipo.isActivo() ? "Activo" : "Dado de baja" };
        }
    };
    private final TablaDeportiva<PartidoCompetencia> partidos = new TablaDeportiva<PartidoCompetencia>(
            "Fecha y hora", "Equipo local", "Equipo visitante", "Entrenador", "Marcador")
    {
        @Override
        protected Object[] crearFila(PartidoCompetencia partido)
        {
            return new Object[] { PresentacionDeportiva.fecha(partido.getFecha()),
                    partido.getEquipoLocal().getNombre(), partido.getEquipoVisitante().getNombre(),
                    partido.getEntrenador().getEmail(), partido.getMarcadorLocal() == null ? "Pendiente"
                            : partido.getMarcadorLocal() + " – " + partido.getMarcadorVisitante() };
        }
    };
    private final JButton inscribir;
    private final JButton programar;

    PanelCompetencias(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        inscribir = competencias.accion("Inscribir equipo", INSCRIBIR, this);
        programar = competencias.accion("Programar partido oficial", PROGRAMAR, this);
        competencias.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelCompetencias.this.actualizarDetalle();
            }
        });
        JTabbedPane detalle = new JTabbedPane();
        detalle.addTab("Equipos inscritos y posiciones", equipos);
        detalle.addTab("Partidos oficiales", partidos);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, competencias, detalle);
        secciones.setResizeWeight(0.46);
        add(secciones);
        refrescar();
    }

    void refrescar()
    {
        competencias.cargar(competenciasPorNombre());
        actualizarDetalle();
    }

    private void actualizarDetalle()
    {
        Competencia competencia = competencias.seleccion();
        equipos.cargar(competencia == null ? List.of() : competencia.getTablaPosiciones());
        partidos.cargar(competencia == null ? List.of() : partidosPorFecha(competencia));
        inscribir.setEnabled(competencia != null);
        programar.setEnabled(competencia != null && contarEquiposActivos(competencia) >= 2);
    }

    private void inscribir()
    {
        Competencia competencia = competencias.seleccion();
        List<Equipo> candidatos = equiposCandidatos(competencia);
        Selector<Equipo> equipo = new Selector<Equipo>(candidatos)
        {
            @Override
            protected String describir(Equipo e)
            {
                return e.getNombre() + " · " + e.getCategoria() + " · " + e.getJugadoresHabilitados().size()
                        + " habilitados";
            }
        };
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo", equipo);
        while (formulario.aceptar(this, "Inscribir equipo · " + competencia.getNombre()))
        {
            try
            {
                sesion.inscribirEquipoCompetencia(competencia,
                        equipo.requerido("No hay equipos disponibles para esta competencia."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            actualizarDetalle();
            break;
        }
    }

    private void programar()
    {
        Competencia competencia = competencias.seleccion();
        if (DialogoProgramarPartido.mostrar(this, "Programar partido oficial", competencia.getEquipos(), sesion,
                competencia))
            actualizarDetalle();
    }

    private List<Competencia> competenciasPorNombre()
    {
        List<Competencia> resultado = new ArrayList<>();
        for (Competencia competencia : Competencia.getCompetencias().values())
        {
            resultado.add(competencia);
        }
        resultado.sort(new Comparator<Competencia>()
        {
            @Override
            public int compare(Competencia primero, Competencia segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private List<Equipo> equiposCandidatos(Competencia competencia)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            if (!equipo.isActivo())
                continue;
            if (equipo.getDeporte() == competencia.getDeporte() && !competencia.getEquipos().contains(equipo))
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

    private List<PartidoCompetencia> partidosPorFecha(Competencia competencia)
    {
        List<PartidoCompetencia> resultado = new ArrayList<>();
        for (PartidoCompetencia partidoCompetencia : competencia.getPartidos())
        {
            resultado.add(partidoCompetencia);
        }
        resultado.sort(new Comparator<PartidoCompetencia>()
        {
            @Override
            public int compare(PartidoCompetencia primero, PartidoCompetencia segundo)
            {
                return primero.getFecha().compareTo(segundo.getFecha());
            }
        });
        return resultado;
    }

    private String nombresCategorias(Competencia c)
    {
        List<String> resultado = new ArrayList<>();
        for (Categoria categoria : c.getCategoriasPermitidas())
        {
            resultado.add(categoria.name());
        }
        return String.join(", ", resultado);
    }

    private long contarEquiposActivos(Competencia competencia)
    {
        long total = 0;
        for (Equipo equipo : competencia.getEquipos())
        {
            if (!equipo.isActivo())
                continue;
            total++;
        }
        return total;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (INSCRIBIR.equals(comando))
        {
            inscribir();
        } else if (PROGRAMAR.equals(comando))
        {
            programar();
        }
    }
}
