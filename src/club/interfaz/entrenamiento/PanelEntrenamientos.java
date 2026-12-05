package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionAcademia;
import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.DeporteIndividual;
import club.deportes.Equipo;
import club.entrenamientos.EstadoAsistencia;
import club.entrenamientos.RegistroEntrenamiento;
import club.entrenamientos.SesionEntrenamiento;
import club.instalaciones.Instalacion;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class PanelEntrenamientos extends JPanel implements ActionListener
{

    private static final String PROGRAMAR = "programar";
    private static final String AGREGAR_CONVOCADOS = "agregarConvocados";
    private static final String RETIRAR_CONVOCADO = "retirarConvocado";
    private static final String REGISTRAR_ASISTENCIA = "registrarAsistencia";

    private final SesionActual sesion;
    private final TablaDeportiva<SesionEntrenamiento> entrenamientos = new TablaDeportiva<SesionEntrenamiento>(
            "Fecha y hora", "Deporte", "Instalación", "Minutos", "Convocados")
    {
        @Override
        protected Object[] crearFila(SesionEntrenamiento elemento)
        {
            return new Object[] { PresentacionDeportiva.fecha(elemento.getFechaHora()),
                    elemento.getDeporte().getNombre(), elemento.getInstalacion().getNombre(),
                    elemento.getDuracion().toMinutes(), elemento.getConvocados().size() };
        }
    };
    private final TablaDeportiva<Socio> convocados = new TablaDeportiva<Socio>("Convocado", "Asistencia",
            "Calificación", "Comentario")
    {
        @Override
        protected Object[] crearFila(Socio socio)
        {
            RegistroEntrenamiento registro = entrenamientos.seleccion().getRegistros().get(socio);
            return new Object[] { socio.getEmail(),
                    registro == null ? "Pendiente" : PresentacionDeportiva.estadoAsistencia(registro.getEstado()),
                    registro == null ? null : registro.getCalificacion(),
                    registro == null ? "" : registro.getComentario() };
        }
    };
    private final JButton agregar;
    private final JButton retirar;
    private final JButton asistencia;

    PanelEntrenamientos(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        entrenamientos.accion("Programar entrenamiento", PROGRAMAR, this);
        agregar = convocados.accion("Agregar convocados", AGREGAR_CONVOCADOS, this);
        retirar = convocados.accion("Retirar convocado", RETIRAR_CONVOCADO, this);
        asistencia = convocados.accion("Registrar asistencia", REGISTRAR_ASISTENCIA, this);
        entrenamientos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelEntrenamientos.this.cargarConvocados();
            }
        });
        convocados.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelEntrenamientos.this.actualizarAcciones();
            }
        });
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, entrenamientos, convocados);
        secciones.setResizeWeight(0.5);
        add(secciones);
        refrescar();
    }

    private void refrescar()
    {
        entrenamientos.cargar(sesionesDelEntrenador());
        cargarConvocados();
    }

    private void cargarConvocados()
    {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        convocados.cargar(elegido == null ? List.of() : elegido.getConvocados());
        actualizarAcciones();
    }

    private void actualizarAcciones()
    {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio jugador = convocados.seleccion();
        agregar.setEnabled(elegido != null);
        retirar.setEnabled(elegido != null && jugador != null && !elegido.getRegistros().containsKey(jugador));
        asistencia.setEnabled(elegido != null && jugador != null);
    }

    private void programar()
    {
        Selector<Deporte> deporte = new Selector<Deporte>(deportesPorNombre())
        {
            @Override
            protected String describir(Deporte elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<Instalacion> instalacion = new Selector<Instalacion>(List.of())
        {
            @Override
            protected String describir(Instalacion elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<Equipo> equipo = new Selector<Equipo>(List.of())
        {
            @Override
            protected String describir(Equipo elemento)
            {
                return elemento.getNombre();
            }
        };
        JList<Socio> socios = listaConvocados();
        DefaultListModel<Socio> modelo = new DefaultListModel<>();
        socios.setModel(modelo);
        JScrollPane lista = new JScrollPane(socios);
        java.awt.CardLayout opciones = new java.awt.CardLayout();
        JPanel candidatos = new JPanel(opciones);
        candidatos.add(equipo, "equipo");
        candidatos.add(lista, "socios");
        class ActualizarListener implements ActionListener
        {
            public void actualizar()
            {
                Deporte elegido = deporte.valor();
                instalacion.cargar(instalaciones(elegido));
                if (elegido instanceof DeporteIndividual)
                {
                    DeporteIndividual disciplina = (DeporteIndividual) elegido;
                    modelo.clear();
                    modelo.addAll(sociosDe(disciplina, List.of()));
                    opciones.show(candidatos, "socios");
                } else
                {
                    equipo.cargar(equiposDe(elegido));
                    opciones.show(candidatos, "equipo");
                }
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                actualizar();
            }
        }
        ActualizarListener alActualizar = new ActualizarListener();
        deporte.addActionListener(alActualizar);
        alActualizar.actualizar();

        LocalDateTime sugerida = LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
        JTextField dia = new JTextField(sugerida.toLocalDate().toString(), 12);
        JTextField hora = new JTextField(sugerida.toLocalTime().toString(), 8);
        JSpinner minutos = FormularioDeportivo.entero(60, 1, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Deporte", deporte);
        formulario.agregar("Instalación", instalacion);
        formulario.agregar("Fecha (AAAA-MM-DD)", dia);
        formulario.agregar("Hora (HH:mm)", hora);
        formulario.agregar("Duración en minutos", minutos);
        formulario.agregar("Equipo o jugadores", candidatos);
        while (formulario.aceptar(this, "Programar entrenamiento"))
        {
            try
            {
                Deporte elegido = deporte.requerido("Selecciona un deporte.");
                Instalacion lugar = instalacion.requerido("Selecciona una instalación.");
                LocalDateTime fecha = FormularioDeportivo.fechaHora(dia, hora);
                Duration duracion = Duration.ofMinutes(FormularioDeportivo.valorEntero(minutos));
                if (elegido instanceof DeporteConjunto)
                {
                    sesion.programarSesionEntrenamiento(elegido, lugar, fecha, duracion,
                            equipo.requerido("Selecciona un equipo."));
                } else
                {
                    sesion.programarSesionEntrenamiento(elegido, lugar, fecha, duracion,
                            socios.getSelectedValuesList());
                }
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void agregarConvocados()
    {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        FormularioDeportivo formulario = new FormularioDeportivo();
        Runnable guardar;
        if (elegido.getDeporte() instanceof DeporteConjunto)
        {
            Selector<Equipo> equipo = new Selector<Equipo>(equiposDe(elegido.getDeporte()))
            {
                @Override
                protected String describir(Equipo elemento)
                {
                    return elemento.getNombre();
                }
            };
            formulario.agregar("Equipo", equipo);
            guardar = new Runnable()
            {
                @Override
                public void run()
                {
                    sesion.convocarEquipo(elegido, equipo.requerido("Selecciona un equipo."));
                }
            };
        } else
        {
            JList<Socio> socios = listaConvocados();
            DefaultListModel<Socio> modelo = new DefaultListModel<>();
            modelo.addAll(sociosDe((DeporteIndividual) elegido.getDeporte(), elegido.getConvocados()));
            socios.setModel(modelo);
            formulario.agregar("Jugadores", new JScrollPane(socios));
            guardar = new Runnable()
            {
                @Override
                public void run()
                {
                    List<Socio> seleccionados = socios.getSelectedValuesList();
                    if (seleccionados.isEmpty())
                        throw new IllegalArgumentException("Selecciona al menos un jugador.");
                    sesion.convocarSocios(elegido, seleccionados);
                }
            };
        }
        while (formulario.aceptar(this, "Agregar convocados"))
        {
            try
            {
                guardar.run();
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void retirarConvocado()
    {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio socio = convocados.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Retirar a " + socio.getEmail() + " de la convocatoria?",
                "Retirar convocado", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
        {
            sesion.eliminarConvocado(elegido, socio);
            refrescar();
        }
    }

    private void registrarAsistencia()
    {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio socio = convocados.seleccion();
        RegistroEntrenamiento anterior = elegido.getRegistros().get(socio);
        Selector<EstadoAsistencia> estado = new Selector<EstadoAsistencia>(
                Arrays.asList(EstadoAsistencia.values()))
        {
            @Override
            protected String describir(EstadoAsistencia elemento)
            {
                return PresentacionDeportiva.estadoAsistencia(elemento);
            }
        };
        if (anterior != null)
            estado.setSelectedItem(anterior.getEstado());
        Selector<Integer> nota = new Selector<Integer>(List.of(0, 1, 2, 3, 4, 5))
        {
            @Override
            protected String describir(Integer n)
            {
                return n == 0 ? "Sin calificar" : n.toString();
            }
        };
        if (anterior != null && anterior.getCalificacion() != null)
            nota.setSelectedItem(anterior.getCalificacion());
        JTextField comentario = new JTextField(anterior == null ? "" : anterior.getComentario(), 28);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Asistencia", estado);
        formulario.agregar("Calificación", nota);
        formulario.agregar("Comentario opcional", comentario);
        while (formulario.aceptar(this, "Registrar asistencia · " + socio.getEmail()))
        {
            try
            {
                sesion.registrarEntrenamiento(elegido, socio, estado.valor(),
                        nota.valor() == 0 ? null : nota.valor(), comentario.getText().strip());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            cargarConvocados();
            break;
        }
    }

    private static List<Instalacion> instalaciones(Deporte deporte)
    {
        if (deporte == null)
            return List.of();
        return instalacionesParaSesion(deporte);
    }

    private static List<Equipo> equiposDe(Deporte deporte)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            if (!equipo.isActivo())
                continue;
            if (equipo.getDeporte() == deporte && !equipo.getNomina().isEmpty())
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

    private static List<Socio> sociosDe(DeporteIndividual deporte, List<Socio> excluidos)
    {
        List<Socio> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!usuario.isActivo())
                continue;
            if (!(usuario instanceof Socio))
                continue;
            Socio valor = (Socio) usuario;
            if (InscripcionAcademia.estaInscrito(valor, deporte) && !excluidos.contains(valor))
            {
                resultado.add(valor);
            }
        }
        resultado.sort(new Comparator<Socio>()
        {
            @Override
            public int compare(Socio primero, Socio segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private static JList<Socio> listaConvocados()
    {
        JList<Socio> socios = new JList<>();
        socios.setVisibleRowCount(5);
        socios.setFixedCellWidth(270);
        FormularioDeportivo.mostrarCorreos(socios);
        return socios;
    }

    private List<Deporte> deportesPorNombre()
    {
        List<Deporte> resultado = new ArrayList<>();
        for (Deporte deporte : Deporte.getDeportesRegistrados().values())
        {
            resultado.add(deporte);
        }
        resultado.sort(new Comparator<Deporte>()
        {
            @Override
            public int compare(Deporte primero, Deporte segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private List<SesionEntrenamiento> sesionesDelEntrenador()
    {
        List<SesionEntrenamiento> resultado = new ArrayList<>();
        for (SesionEntrenamiento sesionEntrenamiento : SesionEntrenamiento.getSesiones())
        {
            if (sesionEntrenamiento.getEntrenador() == sesion.getUsuarioActual())
            {
                resultado.add(sesionEntrenamiento);
            }
        }
        resultado.sort(new Comparator<SesionEntrenamiento>()
        {
            @Override
            public int compare(SesionEntrenamiento primero, SesionEntrenamiento segundo)
            {
                return segundo.getFechaHora().compareTo(primero.getFechaHora());
            }
        });
        return resultado;
    }

    private static List<Instalacion> instalacionesParaSesion(Deporte deporte)
    {
        List<Instalacion> resultado = new ArrayList<>();
        for (Instalacion instalacion : Instalacion.getInstalaciones().values())
        {
            if (instalacion.getDeporteIndividual() == null
                    || instalacion.getDeporteIndividual().getClass().equals(deporte.getClass()))
            {
                resultado.add(instalacion);
            }
        }
        resultado.sort(new Comparator<Instalacion>()
        {
            @Override
            public int compare(Instalacion primero, Instalacion segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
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
        } else if (AGREGAR_CONVOCADOS.equals(comando))
        {
            agregarConvocados();
        } else if (RETIRAR_CONVOCADO.equals(comando))
        {
            retirarConvocado();
        } else if (REGISTRAR_ASISTENCIA.equals(comando))
        {
            registrarAsistencia();
        }
    }
}
