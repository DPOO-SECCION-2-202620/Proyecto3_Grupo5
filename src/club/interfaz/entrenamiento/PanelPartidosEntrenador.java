package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;

import club.acceso.SesionActual;
import club.competencias.PartidoCompetencia;
import club.deportes.Baloncesto;
import club.deportes.Deporte;
import club.deportes.Futbol;
import club.deportes.Padel;
import club.deportes.Tenis;
import club.deportes.TenisDeMesa;
import club.deportes.Voleibol;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.partidos.EstadisticaBaloncesto;
import club.partidos.EstadisticaFutbol;
import club.partidos.EstadisticaJugador;
import club.partidos.EstadisticaTenis;
import club.partidos.EstadisticaTenisDeMesa;
import club.partidos.EstadisticaVoleibol;
import club.partidos.Partido;
import club.partidos.PartidoInterno;
import club.usuarios.Socio;

final class PanelPartidosEntrenador extends JPanel implements ActionListener
{

    private static final String REGISTRAR_ESTADISTICA = "registrarEstadistica";
    private static final String CUMPLIR_SUSPENSION = "cumplirSuspension";

    private final SesionActual sesion;
    private final TablaDeportiva<Partido> partidos = new TablaDeportiva<Partido>("Fecha y hora", "Tipo", "Deporte",
            "Participantes", "Marcador")
    {
        @Override
        protected Object[] crearFila(Partido partido)
        {
            return new Object[] { PresentacionDeportiva.fechaPartido(partido), tipo(partido),
                    partido.getDeporte().getNombre(), PresentacionDeportiva.encuentro(partido),
                    partido instanceof PartidoCompetencia
                            && ((PartidoCompetencia) partido).getMarcadorLocal() != null
                                    ? ((PartidoCompetencia) partido).getMarcadorLocal() + " – "
                                            + ((PartidoCompetencia) partido).getMarcadorVisitante()
                                    : "—" };
        }
    };
    private final TablaDeportiva<EstadisticaJugador> estadisticas = new TablaDeportiva<EstadisticaJugador>(
            "Jugador", "Estadísticas del partido")
    {
        @Override
        protected Object[] crearFila(EstadisticaJugador elemento)
        {
            return new Object[] { elemento.getSocio().getEmail(), PresentacionDeportiva.estadistica(elemento) };
        }
    };
    private final JButton registrarEstadistica;
    private final JButton marcador;
    private final JButton suspension;

    PanelPartidosEntrenador(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        Selector<String> deporte = new Selector<String>(deportes());
        Selector<String> tipoPartido = new Selector<String>(List.of("Todos", "Interno", "Competencia", "Otro"));
        partidos.control(new JLabel("Deporte"));
        partidos.control(deporte);
        partidos.control(new JLabel("Tipo de partido"));
        partidos.control(tipoPartido);
        Runnable recargar = new Runnable()
        {
            @Override
            public void run()
            {
                partidos.cargar(partidosVisibles(deporte, tipoPartido));
            }
        };
        deporte.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                recargar.run();
            }
        });
        tipoPartido.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                recargar.run();
            }
        });

        registrarEstadistica = estadisticas.accion("Registrar estadísticas", REGISTRAR_ESTADISTICA, this);
        marcador = estadisticas.accion("Registrar marcador", new Runnable()
        {
            @Override
            public void run()
            {
                registrarMarcador(recargar);
            }
        });
        suspension = estadisticas.accion("Cumplir suspensión", CUMPLIR_SUSPENSION, this);
        partidos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelPartidosEntrenador.this.cargarEstadisticas();
            }
        });
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, partidos, estadisticas);
        secciones.setResizeWeight(0.5);
        add(secciones);
        recargar.run();
        cargarEstadisticas();
    }

    private List<Partido> propios()
    {
        List<Partido> resultado = new ArrayList<>();
        for (Partido partido : Partido.getPartidos())
        {
            if (partido.getEntrenador() == sesion.getUsuarioActual())
            {
                resultado.add(partido);
            }
        }
        return resultado;
    }

    private List<String> deportes()
    {
        List<String> nombres = new ArrayList<>(List.of("Todos"));
        nombres.addAll(nombresDeportes());
        return nombres;
    }

    private static String tipo(Partido partido)
    {
        if (partido instanceof PartidoCompetencia)
            return "Competencia";
        if (partido instanceof PartidoInterno)
            return "Interno";
        return "Otro";
    }

    private void cargarEstadisticas()
    {
        Partido partido = partidos.seleccion();
        estadisticas.cargar(partido == null ? List.of() : sesion.consultarEstadisticas(partido));
        registrarEstadistica.setEnabled(partido != null && !partido.getParticipantes().isEmpty());
        marcador.setEnabled(partido instanceof PartidoCompetencia
                && ((PartidoCompetencia) partido).getMarcadorLocal() == null);
        suspension.setEnabled(partido != null && haySuspendidos(partido));
    }

    private void registrarEstadistica()
    {
        Partido partido = partidos.seleccion();
        Deporte deporte = partido.getDeporte();
        Selector<Socio> jugador = new Selector<Socio>(partido.getParticipantes())
        {
            @Override
            protected String describir(Socio elemento)
            {
                return elemento.getEmail();
            }
        };
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Jugador", jugador);
        List<JSpinner> valores = new ArrayList<>();
        for (String campo : metricas(deporte))
        {
            JSpinner valor = cantidad();
            formulario.agregar(campo, valor);
            valores.add(valor);
        }
        JCheckBox roja = new JCheckBox("Recibió tarjeta roja");
        if (deporte instanceof Futbol)
            formulario.agregar("Expulsión", roja);
        while (formulario.aceptar(this, "Registrar estadísticas · " + deporte.getNombre()))
        {
            try
            {
                Socio elegido = jugador.requerido("Selecciona un jugador.");
                int[] datos = leerValores(valores);
                sesion.registrarEstadistica(partido, crearEstadistica(deporte, elegido, datos, roja.isSelected()));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            cargarEstadisticas();
            break;
        }
    }

    private void registrarMarcador(Runnable recargar)
    {
        PartidoCompetencia partido = (PartidoCompetencia) partidos.seleccion();
        JSpinner local = cantidad();
        JSpinner visitante = cantidad();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Local · " + partido.getEquipoLocal().getNombre(), local);
        formulario.agregar("Visitante · " + partido.getEquipoVisitante().getNombre(), visitante);
        while (formulario.aceptar(this, "Registrar marcador"))
        {
            try
            {
                sesion.registrarResultado(partido, FormularioDeportivo.valorEntero(local),
                        FormularioDeportivo.valorEntero(visitante));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            recargar.run();
            break;
        }
    }

    private void cumplirSuspension()
    {
        Partido partido = partidos.seleccion();
        Selector<Socio> socio = new Selector<Socio>(sociosSuspendidos(partido))
        {
            @Override
            protected String describir(Socio s)
            {
                return s.getEmail() + " · " + s.getSuspensionRestante() + " pendientes";
            }
        };
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Jugador suspendido", socio);
        while (formulario.aceptar(this, "Registrar partido de suspensión cumplido"))
        {
            try
            {
                sesion.cumplirPartidoSuspension(socio.requerido("Selecciona un jugador suspendido."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            cargarEstadisticas();
            break;
        }
    }

    private static List<String> metricas(Deporte deporte)
    {
        if (deporte instanceof Futbol)
            return List.of("Goles", "Asistencias", "Tarjetas amarillas");
        if (deporte instanceof Baloncesto)
            return List.of("Puntos", "Rebotes");
        if (deporte instanceof Voleibol)
            return List.of("Aces", "Bloqueos");
        if (deporte instanceof Tenis || deporte instanceof Padel)
            return List.of("Sets ganados", "Games ganados", "Aces", "Errores no forzados");
        if (deporte instanceof TenisDeMesa)
            return List.of("Sets ganados", "Puntos totales");
        return List.of();
    }

    private static EstadisticaJugador crearEstadistica(Deporte deporte, Socio socio, int[] datos, boolean roja)
    {
        if (deporte instanceof Futbol)
            return new EstadisticaFutbol(socio, datos[0], datos[1], datos[2], roja);
        if (deporte instanceof Baloncesto)
            return new EstadisticaBaloncesto(socio, datos[0], datos[1]);
        if (deporte instanceof Voleibol)
            return new EstadisticaVoleibol(socio, datos[0], datos[1]);
        if (deporte instanceof Tenis || deporte instanceof Padel)
            return new EstadisticaTenis(socio, datos[0], datos[1], datos[2], datos[3]);
        if (deporte instanceof TenisDeMesa)
            return new EstadisticaTenisDeMesa(socio, datos[0], datos[1]);
        throw new IllegalArgumentException("El deporte no admite estadísticas.");
    }

    private static JSpinner cantidad()
    {
        return FormularioDeportivo.entero(0, 0, Integer.MAX_VALUE);
    }

    private List<Partido> partidosVisibles(FormularioDeportivo.Selector<String> deporte,
            FormularioDeportivo.Selector<String> tipoPartido)
    {
        List<Partido> resultado = new ArrayList<>();
        for (Partido partido : propios())
        {
            if (!("Todos".equals(deporte.valor()) || partido.getDeporte().getNombre().equals(deporte.valor())))
                continue;
            if ("Todos".equals(tipoPartido.valor()) || tipo(partido).equals(tipoPartido.valor()))
            {
                resultado.add(partido);
            }
        }
        return resultado;
    }

    private List<Socio> sociosSuspendidos(Partido partido)
    {
        List<Socio> resultado = new ArrayList<>();
        for (Socio socio : partido.getParticipantes())
        {
            if (socio.getSuspensionRestante() > 0)
            {
                resultado.add(socio);
            }
        }
        return resultado;
    }

    private List<String> nombresDeportes()
    {
        List<String> resultado = new ArrayList<>();
        for (Partido partido : propios())
        {
            if (!resultado.contains(partido.getDeporte().getNombre()))
                resultado.add(partido.getDeporte().getNombre());
        }
        resultado.sort(null);
        return resultado;
    }

    private boolean haySuspendidos(Partido partido)
    {
        for (Socio socio : partido.getParticipantes())
        {
            if (socio.getSuspensionRestante() > 0)
                return true;
        }
        return false;
    }

    private int[] leerValores(List<JSpinner> valores)
    {
        int[] resultado = new int[valores.size()];
        int indice = 0;
        for (JSpinner jSpinner : valores)
        {
            resultado[indice++] = FormularioDeportivo.valorEntero(jSpinner);
        }
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (REGISTRAR_ESTADISTICA.equals(comando))
        {
            registrarEstadistica();
        } else if (CUMPLIR_SUSPENSION.equals(comando))
        {
            cumplirSuspension();
        }
    }
}
