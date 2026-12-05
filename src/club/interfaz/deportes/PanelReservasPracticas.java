package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionAcademia;
import club.acceso.SesionActual;
import club.deportes.DeporteIndividual;
import club.deportes.Modalidad;
import club.instalaciones.Instalacion;
import club.instalaciones.Reserva;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.partidos.PartidoPractica;
import club.personal.Entrenador;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class PanelReservasPracticas extends JPanel implements ActionListener
{

    private static final String RESERVAR = "reservar";
    private static final String REGISTRAR_PRACTICA = "registrarPractica";

    private final SesionActual sesion;
    private final Socio socio;
    private final TablaDeportiva<Reserva> reservas = new TablaDeportiva<Reserva>("Instalación", "Fecha y hora",
            "Minutos", "Modalidad", "Responsable", "Participantes")
    {
        @Override
        protected Object[] crearFila(Reserva registro)
        {
            return new Object[] { registro.getInstalacion().getNombre(),
                    PresentacionDeportiva.fecha(registro.getFechaHora()), registro.getDuracion().toMinutes(),
                    registro.getModalidad(), registro.getResponsable().getEmail(),
                    nombres(registro.getParticipantes()) };
        }
    };
    private final TablaDeportiva<PartidoPractica> practicas = new TablaDeportiva<PartidoPractica>("Disciplina",
            "Modalidad", "Participantes", "Estado")
    {
        @Override
        protected Object[] crearFila(PartidoPractica partido)
        {
            return new Object[] { partido.getDeporte().getNombre(), partido.getModalidad(),
                    nombres(partido.getParticipantes()), partido.isFinalizado() ? "Finalizado" : "Pendiente" };
        }
    };

    PanelReservasPracticas(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        socio = (Socio) sesion.getUsuarioActual();
        reservas.accion("Nueva reserva", RESERVAR, this);
        practicas.accion("Registrar práctica", REGISTRAR_PRACTICA, this);
        JTabbedPane vistas = new JTabbedPane();
        vistas.addTab("Mis reservas", reservas);
        vistas.addTab("Partidos de práctica", practicas);
        add(vistas);
        refrescar();
    }

    private void refrescar()
    {
        reservas.cargar(reservasDelSocio());
        practicas.cargar(practicasDelSocio());
    }

    private void reservar()
    {
        List<Instalacion> instalaciones = instalacionesDisponibles();
        Selector<Instalacion> instalacion = new Selector<Instalacion>(instalaciones)
        {
            @Override
            protected String describir(Instalacion elemento)
            {
                return elemento.getNombre();
            }
        };
        Participantes<Socio> participantes = new Participantes<>(socio);
        participantes.cargar(sociosActivos());
        Selector<Modalidad> modalidad = elegirModalidad(instalacion);
        LocalDateTime sugerida = LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
        JTextField dia = new JTextField(sugerida.toLocalDate().toString(), 12);
        JTextField hora = new JTextField(sugerida.toLocalTime().toString(), 8);
        JSpinner duracion = FormularioDeportivo.entero(60, 1, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Instalación", instalacion);
        formulario.agregar("Modalidad", modalidad);
        formulario.agregar("Fecha (AAAA-MM-DD)", dia);
        formulario.agregar("Hora (HH:mm)", hora);
        formulario.agregar("Duración en minutos", duracion);
        formulario.agregar("Acompañantes", participantes);
        participantes.ajustarCantidad(modalidad);
        while (formulario.aceptar(this, "Nueva reserva"))
        {
            try
            {
                sesion.reservarInstalacion(participantes.seleccion(modalidad),
                        instalacion.requerido("Selecciona una instalación."),
                        FormularioDeportivo.fechaHora(dia, hora),
                        Duration.ofMinutes(FormularioDeportivo.valorEntero(duracion)), modalidad.valor());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void registrarPractica()
    {
        Selector<DeporteIndividual> deporte = new Selector<DeporteIndividual>(disciplinasDisponibles())
        {
            @Override
            protected String describir(DeporteIndividual elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<Modalidad> modalidad = elegirModalidad(deporte);
        Participantes<Usuario> participantes = new Participantes<>(socio);
        class ActualizarListener implements ActionListener
        {
            public void actualizar()
            {
                DeporteIndividual elegido = deporte.valor();
                participantes.cargar(elegido == null ? List.of() : participantesDisponibles(elegido));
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
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Disciplina", deporte);
        formulario.agregar("Modalidad", modalidad);
        formulario.agregar("Otros jugadores", participantes);
        participantes.ajustarCantidad(modalidad);
        while (formulario.aceptar(this, "Registrar partido de práctica"))
        {
            try
            {
                sesion.programarPartidoPractica(deporte.requerido("Selecciona una disciplina."),
                        modalidad.requerido("Selecciona una modalidad."), participantes.seleccion(modalidad));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private List<Usuario> usuariosActivos()
    {
        List<Usuario> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (usuario != socio && usuario.isActivo())
            {
                resultado.add(usuario);
            }
        }
        resultado.sort(new Comparator<Usuario>()
        {
            @Override
            public int compare(Usuario primero, Usuario segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private static Selector<Modalidad> elegirModalidad(Selector<?> actividad)
    {
        Selector<Modalidad> modalidad = new Selector<Modalidad>(List.of());
        class CargarListener implements ActionListener
        {
            public void cargar()
            {
                Object seleccion = actividad.valor();
                if (seleccion instanceof Instalacion)
                {
                    modalidad.cargar(((Instalacion) seleccion).getModalidades());
                } else if (seleccion instanceof DeporteIndividual)
                {
                    modalidad.cargar(((DeporteIndividual) seleccion).getModalidades());
                } else
                {
                    modalidad.cargar(List.of());
                }
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                cargar();
            }
        }
        CargarListener alCargar = new CargarListener();
        actividad.addActionListener(alCargar);
        alCargar.cargar();
        return modalidad;
    }

    private static String nombres(List<? extends Usuario> usuarios)
    {
        return String.join(", ", correos(usuarios));
    }

    private static final class Participantes<T extends Usuario> extends JPanel
    {

        private final T responsable;
        private final DefaultListModel<T> modelo = new DefaultListModel<>();
        private final JList<T> lista = new JList<>(modelo);
        private final JLabel indicacion = new JLabel();

        Participantes(T responsable)
        {
            super(new BorderLayout(0, 4));
            this.responsable = responsable;
            lista.setVisibleRowCount(5);
            lista.setPrototypeCellValue(responsable);
            FormularioDeportivo.mostrarCorreos(lista);
            add(indicacion, BorderLayout.NORTH);
            add(new JScrollPane(lista), BorderLayout.CENTER);
        }

        void cargar(List<? extends T> opciones)
        {
            modelo.clear();
            modelo.addAll(opciones);
        }

        void ajustarCantidad(Selector<Modalidad> modalidad)
        {
            class AjustarListener implements ActionListener
            {
                public void ajustar()
                {
                    lista.clearSelection();
                    indicacion.setText(modalidad.valor() == null ? "Selecciona primero la modalidad"
                            : "Selecciona " + cupos(modalidad.valor()) + " aparte de ti");
                }

                @Override
                public void actionPerformed(ActionEvent evento)
                {
                    ajustar();
                }
            }
            AjustarListener alAjustar = new AjustarListener();
            modalidad.addActionListener(alAjustar);
            alAjustar.ajustar();
        }

        List<T> seleccion(Selector<Modalidad> selector)
        {
            Modalidad modalidad = selector.requerido("Selecciona una modalidad.");
            List<T> seleccionados = lista.getSelectedValuesList();
            int cupos = cupos(modalidad);
            if (seleccionados.size() != cupos)
                throw new IllegalArgumentException("Selecciona exactamente " + cupos + " acompañantes.");
            List<T> participantes = new ArrayList<>();
            participantes.add(responsable);
            participantes.addAll(seleccionados);
            return participantes;
        }

        private static int cupos(Modalidad modalidad)
        {
            return modalidad == Modalidad.SENCILLOS ? 1 : 3;
        }
    }

    private List<DeporteIndividual> disciplinasDisponibles()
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

    private List<Instalacion> instalacionesDisponibles()
    {
        List<Instalacion> resultado = new ArrayList<>();
        for (Instalacion instalacion : Instalacion.getInstalaciones().values())
        {
            if (!instalacion.getModalidades().isEmpty())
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

    private List<PartidoPractica> practicasDelSocio()
    {
        List<PartidoPractica> resultado = new ArrayList<>();
        for (PartidoPractica partidoPractica : PartidoPractica.getPartidos())
        {
            if (partidoPractica.getParticipantes().contains(socio))
            {
                resultado.add(partidoPractica);
            }
        }
        return resultado;
    }

    private List<Reserva> reservasDelSocio()
    {
        List<Reserva> resultado = new ArrayList<>();
        for (Reserva reserva : Reserva.getReservas())
        {
            if (reserva.getParticipantes().contains(socio))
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

    private List<Socio> sociosActivos()
    {
        List<Socio> resultado = new ArrayList<>();
        for (Usuario usuario : usuariosActivos())
        {
            if (usuario instanceof Socio)
            {
                resultado.add((Socio) usuario);
            }
        }
        return resultado;
    }

    private List<Usuario> participantesDisponibles(DeporteIndividual elegido)
    {
        List<Usuario> resultado = new ArrayList<>();
        for (Usuario usuario : usuariosActivos())
        {
            if (usuario instanceof Entrenador
                    || usuario instanceof Socio && InscripcionAcademia.estaInscrito(((Socio) usuario), elegido))
            {
                resultado.add(usuario);
            }
        }
        return resultado;
    }

    private static List<String> correos(List<? extends Usuario> usuarios)
    {
        List<String> resultado = new ArrayList<>();
        for (Usuario usuario : usuarios)
        {
            resultado.add(usuario.getEmail());
        }
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (RESERVAR.equals(comando))
        {
            reservar();
        } else if (REGISTRAR_PRACTICA.equals(comando))
        {
            registrarPractica();
        }
    }
}
