package club.interfaz.reportes;

import java.awt.BorderLayout;
import java.awt.Color;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import club.Inscripciones.InscripcionAcademia;
import club.acceso.SesionActual;
import club.competencias.Competencia;
import club.competencias.PartidoCompetencia;
import club.deportes.Deporte;
import club.deportes.DeporteIndividual;
import club.deportes.Equipo;
import club.deportes.Nivel;
import club.entrenamientos.RegistroEntrenamiento;
import club.entrenamientos.SesionEntrenamiento;
import club.instalaciones.Instalacion;
import club.instalaciones.Reserva;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.partidos.Partido;
import club.partidos.PartidoInterno;
import club.personal.Entrenador;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class PanelConsultasDeportivas extends JTabbedPane
{

    private final SesionActual sesion;
    private final List<Runnable> consultas = new ArrayList<>();

    PanelConsultasDeportivas(SesionActual sesion)
    {
        this.sesion = sesion;
        agregarResultados();
        agregarAsistencias();
        agregarRankings();
        agregarReservas();
        agregarSesiones();
        addChangeListener(new ChangeListener()
        {
            @Override
            public void stateChanged(ChangeEvent e)
            {
                refrescar();
            }
        });
        refrescar();
    }

    void refrescar()
    {
        int indice = getSelectedIndex();
        if (indice >= 0)
            consultas.get(indice).run();
    }

    private void agregarResultados()
    {
        TablaDeportiva<Partido> tabla = new TablaDeportiva<Partido>("Fecha y hora", "Deporte",
                "Competencia o tipo", "Participantes", "Entrenador", "Marcador")
        {
            @Override
            protected Object[] crearFila(Partido partido)
            {
                return new Object[] { PresentacionDeportiva.fechaPartido(partido),
                        partido.getDeporte().getNombre(), competicion(partido),
                        PresentacionDeportiva.encuentro(partido), partido.getEntrenador().getEmail(),
                        marcador(partido) };
            }
        };
        Filtro<Deporte> deporte = new Filtro<Deporte>(tabla, "Deporte")
        {
            @Override
            List<Deporte> opciones()
            {
                return PanelConsultasDeportivas.deportes();
            }

            @Override
            String nombre(Deporte valor)
            {
                return valor.getNombre();
            }
        };
        Filtro<Equipo> equipo = new Filtro<Equipo>(tabla, "Equipo")
        {
            @Override
            List<Equipo> opciones()
            {
                return equiposPorNombre();
            }

            @Override
            String nombre(Equipo valor)
            {
                return valor.getNombre();
            }
        };
        Filtro<Competencia> competencia = new Filtro<Competencia>(tabla, "Competencia")
        {
            @Override
            List<Competencia> opciones()
            {
                return competenciasPorNombre();
            }

            @Override
            String nombre(Competencia valor)
            {
                return valor.getNombre();
            }
        };
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Resultados de partidos", tabla, fechas, new Runnable()
        {
            @Override
            public void run()
            {
                tabla.cargar(resultadosFiltrados(deporte, equipo, competencia, fechas));
            }
        }, deporte, equipo, competencia);
    }

    private void agregarAsistencias()
    {
        TablaDeportiva<RegistroEntrenamiento> tabla = new TablaDeportiva<RegistroEntrenamiento>("Fecha y hora",
                "Deporte", "Jugador", "Asistencia", "Calificación", "Comentario")
        {
            @Override
            protected Object[] crearFila(RegistroEntrenamiento registro)
            {
                return new Object[] { PresentacionDeportiva.fecha(registro.getSesion().getFechaHora()),
                        registro.getSesion().getDeporte().getNombre(), registro.getSocio().getEmail(),
                        PresentacionDeportiva.estadoAsistencia(registro.getEstado()), registro.getCalificacion(),
                        registro.getComentario() };
            }
        };
        Filtro<Deporte> deporte = new Filtro<Deporte>(tabla, "Deporte")
        {
            @Override
            List<Deporte> opciones()
            {
                return PanelConsultasDeportivas.deportes();
            }

            @Override
            String nombre(Deporte valor)
            {
                return valor.getNombre();
            }
        };
        Filtro<Socio> socio = new Filtro<Socio>(tabla, "Jugador")
        {
            @Override
            List<Socio> opciones()
            {
                return usuarios(Socio.class);
            }

            @Override
            String nombre(Socio valor)
            {
                return valor.getEmail();
            }
        };
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Registros de asistencia", tabla, fechas, new Runnable()
        {
            @Override
            public void run()
            {
                tabla.cargar(asistenciasFiltradas(deporte, socio, fechas));
            }
        }, deporte, socio);
    }

    private void agregarRankings()
    {
        TablaDeportiva<InscripcionAcademia> tabla = new TablaDeportiva<InscripcionAcademia>("Disciplina",
                "Jugador", "Nivel", "Puntaje ELO")
        {
            @Override
            protected Object[] crearFila(InscripcionAcademia inscripcion)
            {
                return new Object[] { inscripcion.getDeporte().getNombre(), inscripcion.getSocio().getEmail(),
                        inscripcion.getNivel(), inscripcion.getElo() };
            }
        };
        Filtro<DeporteIndividual> deporte = new Filtro<DeporteIndividual>(tabla, "Disciplina")
        {
            @Override
            List<DeporteIndividual> opciones()
            {
                return disciplinasIndividuales();
            }

            @Override
            String nombre(DeporteIndividual valor)
            {
                return valor.getNombre();
            }
        };
        Filtro<Nivel> nivel = new Filtro<Nivel>(tabla, "Nivel")
        {
            @Override
            List<Nivel> opciones()
            {
                return Arrays.asList(Nivel.values());
            }

            @Override
            String nombre(Nivel valor)
            {
                return valor.name();
            }
        };
        agregarConsulta("Rankings individuales", tabla, null, new Runnable()
        {
            @Override
            public void run()
            {
                tabla.cargar(rankingsFiltrados(deporte, nivel));
            }
        }, deporte, nivel);
    }

    private void agregarReservas()
    {
        TablaDeportiva<Reserva> tabla = new TablaDeportiva<Reserva>("Fecha y hora", "Instalación", "Modalidad",
                "Responsable", "Jugadores", "Minutos")
        {
            @Override
            protected Object[] crearFila(Reserva registro)
            {
                return new Object[] { PresentacionDeportiva.fecha(registro.getFechaHora()),
                        registro.getInstalacion().getNombre(), registro.getModalidad(),
                        registro.getResponsable().getEmail(), registro.getCantidadJugadores(),
                        registro.getDuracion().toMinutes() };
            }
        };
        Filtro<Instalacion> instalacion = new Filtro<Instalacion>(tabla, "Instalación")
        {
            @Override
            List<Instalacion> opciones()
            {
                return instalacionesPorNombre();
            }

            @Override
            String nombre(Instalacion valor)
            {
                return valor.getNombre();
            }
        };
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Historial de reservas", tabla, fechas, new Runnable()
        {
            @Override
            public void run()
            {
                tabla.cargar(reservasFiltradas(instalacion, fechas));
            }
        }, instalacion);
    }

    private void agregarSesiones()
    {
        TablaDeportiva<SesionEntrenamiento> tabla = new TablaDeportiva<SesionEntrenamiento>("Fecha y hora",
                "Deporte", "Instalación", "Entrenador", "Convocados", "Minutos")
        {
            @Override
            protected Object[] crearFila(SesionEntrenamiento elemento)
            {
                return new Object[] { PresentacionDeportiva.fecha(elemento.getFechaHora()),
                        elemento.getDeporte().getNombre(), elemento.getInstalacion().getNombre(),
                        elemento.getEntrenador().getEmail(), elemento.getConvocados().size(),
                        elemento.getDuracion().toMinutes() };
            }
        };
        Filtro<Deporte> deporte = new Filtro<Deporte>(tabla, "Deporte")
        {
            @Override
            List<Deporte> opciones()
            {
                return PanelConsultasDeportivas.deportes();
            }

            @Override
            String nombre(Deporte valor)
            {
                return valor.getNombre();
            }
        };
        Filtro<Entrenador> entrenador = new Filtro<Entrenador>(tabla, "Entrenador")
        {
            @Override
            List<Entrenador> opciones()
            {
                return usuarios(Entrenador.class);
            }

            @Override
            String nombre(Entrenador valor)
            {
                return valor.getEmail();
            }
        };
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Sesiones de entrenamiento", tabla, fechas, new Runnable()
        {
            @Override
            public void run()
            {
                tabla.cargar(sesionesFiltradas(deporte, entrenador, fechas));
            }
        }, deporte, entrenador);
    }

    private void agregarConsulta(String titulo, TablaDeportiva<?> tabla, FiltroFechas fechas, Runnable consultar,
            Filtro<?>... filtros)
    {
        JLabel mensaje = new JLabel();
        mensaje.setForeground(new Color(0x9C2929));
        mensaje.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 12, 12));
        mensaje.setVisible(false);
        JPanel consulta = new JPanel(new BorderLayout());
        consulta.add(tabla, BorderLayout.CENTER);
        consulta.add(mensaje, BorderLayout.SOUTH);
        Runnable actualizar = new Runnable()
        {
            @Override
            public void run()
            {
                try
                {
                    if (fechas != null)
                        fechas.validar();
                    for (Filtro<?> filtro : filtros)
                        filtro.recargar();
                    consultar.run();
                    mensaje.setVisible(false);
                } catch (IllegalArgumentException error)
                {
                    tabla.cargar(List.of());
                    mensaje.setText(error.getMessage());
                    mensaje.setVisible(true);
                }
            }
        };
        tabla.accion("Aplicar filtros", actualizar);
        consultas.add(actualizar);
        addTab(titulo, consulta);
    }

    private static LocalDateTime fechaPartido(Partido partido)
    {
        if (partido instanceof PartidoInterno)
            return ((PartidoInterno) partido).getFecha();
        if (partido instanceof PartidoCompetencia)
            return ((PartidoCompetencia) partido).getFecha();
        return null;
    }

    private static String competicion(Partido partido)
    {
        if (partido instanceof PartidoCompetencia)
            return ((PartidoCompetencia) partido).getCompetencia().getNombre();
        return partido instanceof PartidoInterno ? "Partido interno" : "Otro evento";
    }

    private static String marcador(Partido partido)
    {
        if (!(partido instanceof PartidoCompetencia))
            return "—";
        return ((PartidoCompetencia) partido).getMarcadorLocal() == null ? "Pendiente"
                : ((PartidoCompetencia) partido).getMarcadorLocal() + " – "
                        + ((PartidoCompetencia) partido).getMarcadorVisitante();
    }

    private static boolean incluyeEquipo(Partido partido, Equipo equipo)
    {
        if (equipo == null)
            return true;
        if (partido instanceof PartidoInterno)
            return equipo == ((PartidoInterno) partido).getEquipoLocal()
                    || equipo == ((PartidoInterno) partido).getEquipoVisitante();
        return partido instanceof PartidoCompetencia && (equipo == ((PartidoCompetencia) partido).getEquipoLocal()
                || equipo == ((PartidoCompetencia) partido).getEquipoVisitante());
    }

    private static List<Deporte> deportes()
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

    private static <T extends Usuario> List<T> usuarios(Class<T> tipo)
    {
        List<T> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!tipo.isInstance(usuario))
                continue;
            resultado.add(tipo.cast(usuario));
        }
        resultado.sort(new Comparator<T>()
        {
            @Override
            public int compare(T primero, T segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private static final class OpcionFiltro<T>
    {
        private final T valor;
        private final String etiqueta;

        private OpcionFiltro(T valor, String etiqueta)
        {
            this.valor = valor;
            this.etiqueta = etiqueta;
        }

        public T valor()
        {
            return valor;
        }

        public String etiqueta()
        {
            return etiqueta;
        }

        @Override
        public boolean equals(Object otro)
        {
            if (!(otro instanceof OpcionFiltro<?>))
                return false;
            OpcionFiltro<?> opcion = (OpcionFiltro<?>) otro;
            return java.util.Objects.equals(valor, opcion.valor)
                    && java.util.Objects.equals(etiqueta, opcion.etiqueta);
        }

        @Override
        public int hashCode()
        {
            return java.util.Objects.hash(valor, etiqueta);
        }
    }

    private static abstract class Filtro<T>
    {
        private final Selector<OpcionFiltro<T>> selector = new Selector<OpcionFiltro<T>>(List.of())
        {
            @Override
            protected String describir(OpcionFiltro<T> elemento)
            {
                return elemento.etiqueta();
            }
        };

        abstract List<T> opciones();

        abstract String nombre(T valor);

        Filtro(TablaDeportiva<?> tabla, String etiqueta)
        {
            selector.setPrototypeDisplayValue(new OpcionFiltro<>(null, "Seleccionar filtro"));
            JLabel rotulo = new JLabel(etiqueta);
            rotulo.setLabelFor(selector);
            tabla.control(rotulo);
            tabla.control(selector);
        }

        void recargar()
        {
            OpcionFiltro<T> seleccion = selector.valor();
            List<OpcionFiltro<T>> valores = new ArrayList<>();
            valores.add(new OpcionFiltro<>(null, "Cualquiera"));
            for (T valor : opciones())
            {
                valores.add(new OpcionFiltro<>(valor, nombre(valor)));
            }
            selector.cargar(valores);
            if (seleccion != null && valores.contains(seleccion))
                selector.setSelectedItem(seleccion);
        }

        T valor()
        {
            return selector.valor().valor();
        }

        boolean incluye(T valor)
        {
            return valor() == null || valor().equals(valor);
        }
    }

    private static final class FiltroFechas
    {
        private final JTextField desde = new JTextField(8);
        private final JTextField hasta = new JTextField(8);
        private LocalDate inicio;
        private LocalDate fin;

        FiltroFechas(TablaDeportiva<?> tabla)
        {
            JLabel etiquetaDesde = new JLabel("Desde");
            JLabel etiquetaHasta = new JLabel("Hasta");
            etiquetaDesde.setLabelFor(desde);
            etiquetaHasta.setLabelFor(hasta);
            desde.setToolTipText("Fecha inicial opcional en formato AAAA-MM-DD");
            hasta.setToolTipText("Fecha final opcional en formato AAAA-MM-DD");
            tabla.control(etiquetaDesde);
            tabla.control(desde);
            tabla.control(etiquetaHasta);
            tabla.control(hasta);
        }

        void validar()
        {
            inicio = desde.getText().isBlank() ? null : FormularioDeportivo.fecha(desde);
            fin = hasta.getText().isBlank() ? null : FormularioDeportivo.fecha(hasta);
            if (inicio != null && fin != null && inicio.isAfter(fin))
            {
                throw new IllegalArgumentException("La fecha inicial debe ser anterior o igual a la fecha final.");
            }
        }

        boolean incluye(LocalDateTime fecha)
        {
            if (inicio == null && fin == null)
                return true;
            if (fecha == null)
                return false;
            LocalDate dia = fecha.toLocalDate();
            return (inicio == null || !dia.isBefore(inicio)) && (fin == null || !dia.isAfter(fin));
        }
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

    private List<DeporteIndividual> disciplinasIndividuales()
    {
        List<DeporteIndividual> resultado = new ArrayList<>();
        for (Deporte deporte : deportes())
        {
            if (deporte instanceof DeporteIndividual)
            {
                resultado.add((DeporteIndividual) deporte);
            }
        }
        return resultado;
    }

    private List<Equipo> equiposPorNombre()
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            resultado.add(equipo);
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

    private List<InscripcionAcademia> rankingsFiltrados(Filtro<DeporteIndividual> deporte, Filtro<Nivel> nivel)
    {
        List<InscripcionAcademia> resultado = new ArrayList<>();
        for (InscripcionAcademia inscripcionAcademia : sesion.generarReporteDeportivo().getRankings())
        {
            if (deporte.incluye(inscripcionAcademia.getDeporte()) && nivel.incluye(inscripcionAcademia.getNivel()))
            {
                resultado.add(inscripcionAcademia);
            }
        }
        resultado.sort(new Comparator<InscripcionAcademia>()
        {
            @Override
            public int compare(InscripcionAcademia primero, InscripcionAcademia segundo)
            {
                int orden = Double.compare(segundo.getElo(), primero.getElo());
                if (orden != 0)
                    return orden;
                return primero.getSocio().getEmail().compareTo(segundo.getSocio().getEmail());
            }
        });
        return resultado;
    }

    private List<Instalacion> instalacionesPorNombre()
    {
        List<Instalacion> resultado = new ArrayList<>();
        for (Instalacion instalacion : Instalacion.getInstalaciones().values())
        {
            resultado.add(instalacion);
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

    private List<Partido> resultadosFiltrados(Filtro<Deporte> deporte, Filtro<Equipo> equipo,
            Filtro<Competencia> competencia, FiltroFechas fechas)
    {
        List<Partido> resultado = new ArrayList<>();
        for (Partido partido : sesion.generarReporteDeportivo().getResultados())
        {
            if (!(deporte.incluye(partido.getDeporte()) && incluyeEquipo(partido, equipo.valor())))
                continue;
            if (!(competencia.incluye(
                    partido instanceof PartidoCompetencia ? ((PartidoCompetencia) partido).getCompetencia()
                            : null)))
                continue;
            if (fechas.incluye(fechaPartido(partido)))
            {
                resultado.add(partido);
            }
        }
        return resultado;
    }

    private List<RegistroEntrenamiento> asistenciasFiltradas(Filtro<Deporte> deporte, Filtro<Socio> socio,
            FiltroFechas fechas)
    {
        List<RegistroEntrenamiento> resultado = new ArrayList<>();
        for (RegistroEntrenamiento registroEntrenamiento : sesion.generarReporteDeportivo().getAsistencias())
        {
            if (!(deporte.incluye(registroEntrenamiento.getSesion().getDeporte())
                    && socio.incluye(registroEntrenamiento.getSocio())))
                continue;
            if (fechas.incluye(registroEntrenamiento.getSesion().getFechaHora()))
            {
                resultado.add(registroEntrenamiento);
            }
        }
        resultado.sort(new Comparator<RegistroEntrenamiento>()
        {
            @Override
            public int compare(RegistroEntrenamiento primero, RegistroEntrenamiento segundo)
            {
                int orden = segundo.getSesion().getFechaHora().compareTo(primero.getSesion().getFechaHora());
                if (orden != 0)
                    return orden;
                return primero.getSocio().getEmail().compareTo(segundo.getSocio().getEmail());
            }
        });
        return resultado;
    }

    private List<Reserva> reservasFiltradas(Filtro<Instalacion> instalacion, FiltroFechas fechas)
    {
        List<Reserva> resultado = new ArrayList<>();
        for (Reserva reserva : sesion.consultarReservasAdministrativas())
        {
            if (instalacion.incluye(reserva.getInstalacion()) && fechas.incluye(reserva.getFechaHora()))
            {
                resultado.add(reserva);
            }
        }
        resultado.sort(new Comparator<Reserva>()
        {
            @Override
            public int compare(Reserva primero, Reserva segundo)
            {
                return segundo.getFechaHora().compareTo(primero.getFechaHora());
            }
        });
        return resultado;
    }

    private List<SesionEntrenamiento> sesionesFiltradas(Filtro<Deporte> deporte, Filtro<Entrenador> entrenador,
            FiltroFechas fechas)
    {
        List<SesionEntrenamiento> resultado = new ArrayList<>();
        for (SesionEntrenamiento sesionEntrenamiento : sesion.consultarSesionesAdministrativas())
        {
            if (deporte.incluye(sesionEntrenamiento.getDeporte())
                    && entrenador.incluye(sesionEntrenamiento.getEntrenador())
                    && fechas.incluye(sesionEntrenamiento.getFechaHora()))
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
}
