package club.interfaz.torneos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.Empleado;
import club.personal.Entrenador;
import club.torneos.CatalogoTorneos;
import club.torneos.EncuentroTorneo;
import club.torneos.EstadoTorneo;
import club.torneos.InscripcionTorneo;
import club.torneos.ModalidadTorneo;
import club.torneos.TorneoInterno;
import club.usuarios.Administrador;
import club.usuarios.Usuario;

public final class PanelTorneos extends JPanel implements ActionListener
{

    private final SesionActual sesion;
    private final Usuario usuario;
    private final DialogosTorneo dialogos;
    private final TablaDeportiva<TorneoInterno> torneos = new TablaDeportiva<TorneoInterno>("Torneo", "Disciplina",
            "Categoría o nivel", "Modalidad", "Tipo", "Inicio", "Estado", "Cupos libres")
    {
        @Override
        protected Object[] crearFila(TorneoInterno elemento)
        {
            return new Object[] { elemento.getId(), elemento.getDeporte().getNombre(), elemento.getCategoria(),
                    elemento.getModalidad(), elemento.getTipo(),
                    PresentacionDeportiva.fecha(elemento.getFechaInicio()),
                    PresentacionTorneo.estado(elemento.getEstado()), elemento.getCuposDisponibles() };
        }
    };
    private final PanelDetalleTorneo detalle = new PanelDetalleTorneo();
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING));
    private final Selector<String> estado = new Selector<String>(filtro(estadosDisponibles()));
    private final Selector<String> modalidad = new Selector<String>(filtro(modalidadesDisponibles()));
    private final Selector<String> disciplina = new Selector<String>(filtro(nombresDisciplinas()));

    private final JButton iniciar = new JButton("Iniciar torneo");
    private final JButton externa = new JButton("Inscribir externo");
    private final JButton encuentro = new JButton("Registrar encuentro");
    private final JButton resultado = new JButton("Registrar resultado");
    private final JButton finalizar = new JButton("Finalizar torneo");
    private final JButton inscribirme = new JButton("Inscribirme");
    private final JButton retirarme = new JButton("Retirarme");
    private final JButton inscribirEquipo = new JButton("Inscribir equipo");

    public PanelTorneos(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        usuario = sesion.getUsuarioActual();
        dialogos = new DialogosTorneo(this, sesion);
        torneos.control(new JLabel("Disciplina"));
        torneos.control(disciplina);
        torneos.control(new JLabel("Modalidad"));
        torneos.control(modalidad);
        torneos.control(new JLabel("Estado"));
        torneos.control(estado);
        disciplina.addActionListener(this);
        modalidad.addActionListener(this);
        estado.addActionListener(this);
        torneos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelTorneos.this.mostrarDetalle();
            }
        });

        if (usuario instanceof Administrador)
            prepararAdministrador();
        else
            prepararParticipante();
        JPanel informacion = new JPanel(new BorderLayout());
        informacion.add(acciones, BorderLayout.NORTH);
        informacion.add(detalle, BorderLayout.CENTER);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, torneos, informacion);
        secciones.setResizeWeight(0.42);
        add(secciones);
        refrescar();
    }

    private void prepararAdministrador()
    {
        torneos.accion("Crear torneo", new Runnable()
        {
            @Override
            public void run()
            {
                refrescarSiCambio(dialogos.crear());
            }
        });
        acciones.add(iniciar);
        acciones.add(externa);
        acciones.add(encuentro);
        acciones.add(resultado);
        acciones.add(finalizar);
        iniciar.addActionListener(this);
        externa.addActionListener(this);
        encuentro.addActionListener(this);
        resultado.addActionListener(this);
        finalizar.addActionListener(this);
    }

    private void prepararParticipante()
    {
        acciones.add(inscribirme);
        acciones.add(retirarme);
        inscribirme.addActionListener(this);
        retirarme.addActionListener(this);
        if (usuario instanceof Entrenador)
        {
            acciones.add(inscribirEquipo);
            inscribirEquipo.addActionListener(this);
        }
        if (usuario instanceof Empleado)
        {
            acciones.add(new JLabel(
                    "Torneos competitivos del personal · Inscripción sin costo y sin premio en efectivo"));
        }
    }

    private void refrescar()
    {
        torneos.cargar(torneosVisibles());
        mostrarDetalle();
    }

    private void mostrarDetalle()
    {
        TorneoInterno torneo = torneos.seleccion();
        detalle.mostrar(torneo, usuario);
        boolean pendiente = torneo != null && torneo.getEstado() == EstadoTorneo.PENDIENTE;
        boolean enCurso = torneo != null && torneo.getEstado() == EstadoTorneo.EN_CURSO;
        boolean propio = torneo != null && torneo.getAdministradorResponsable() == usuario;
        boolean equipos = torneo != null && torneo.getModalidad() == ModalidadTorneo.EQUIPOS;
        boolean hayCupos = pendiente && torneo.getCuposDisponibles() > 0;
        boolean inscrito = torneo != null && torneo.estaInscrito(usuario);

        iniciar.setEnabled(propio && pendiente);
        externa.setEnabled(propio && hayCupos && !equipos);
        encuentro.setEnabled(propio && enCurso && contarInscripcionesActivas(torneo) >= 2);
        resultado.setEnabled(propio && enCurso && hayEncuentrosPendientes(torneo));
        finalizar.setEnabled(propio && enCurso);
        inscribirme.setEnabled(hayCupos && !equipos && !inscrito);
        retirarme.setEnabled(pendiente && inscrito);
        inscribirEquipo.setEnabled(hayCupos && equipos);
    }

    private void refrescarSiCambio(boolean cambio)
    {
        if (cambio)
            refrescar();
    }

    private void confirmar(String titulo, String mensaje, Runnable operacion)
    {
        if (JOptionPane.showConfirmDialog(this, mensaje, titulo,
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        try
        {
            operacion.run();
            refrescar();
        } catch (IllegalArgumentException | IllegalStateException error)
        {
            JOptionPane.showMessageDialog(this, error.getMessage(), titulo, JOptionPane.ERROR_MESSAGE);
        }
    }

    private static List<String> filtro(List<String> opciones)
    {
        List<String> filtro = new ArrayList<>(List.of("Todas"));
        filtro.addAll(opciones);
        return filtro;
    }

    private static boolean coincide(String filtro, String valor)
    {
        return "Todas".equals(filtro) || valor.equals(filtro);
    }

    private List<String> estadosDisponibles()
    {
        List<String> resultado = new ArrayList<>();
        for (EstadoTorneo estadoTorneo : EstadoTorneo.values())
        {
            resultado.add(PresentacionTorneo.estado(estadoTorneo));
        }
        return resultado;
    }

    private List<String> modalidadesDisponibles()
    {
        List<String> resultado = new ArrayList<>();
        for (ModalidadTorneo modalidadTorneo : ModalidadTorneo.values())
        {
            resultado.add(modalidadTorneo.name());
        }
        return resultado;
    }

    private List<String> nombresDisciplinas()
    {
        List<String> resultado = new ArrayList<>();
        for (Deporte deporte : Deporte.getDeportesRegistrados().values())
        {
            resultado.add(deporte.getNombre());
        }
        resultado.sort(null);
        return resultado;
    }

    private List<TorneoInterno> torneosVisibles()
    {
        List<TorneoInterno> resultado = new ArrayList<>();
        for (TorneoInterno torneoInterno : CatalogoTorneos.getTorneos())
        {
            if (coincide(disciplina.valor(), torneoInterno.getDeporte().getNombre())
                    && coincide(modalidad.valor(), torneoInterno.getModalidad().name())
                    && coincide(estado.valor(), PresentacionTorneo.estado(torneoInterno.getEstado())))
            {
                resultado.add(torneoInterno);
            }
        }
        resultado.sort(new Comparator<TorneoInterno>()
        {
            @Override
            public int compare(TorneoInterno primero, TorneoInterno segundo)
            {
                return Integer.compare(segundo.getId(), primero.getId());
            }
        });
        return resultado;
    }

    private boolean hayEncuentrosPendientes(TorneoInterno torneo)
    {
        for (EncuentroTorneo encuentroTorneo : torneo.getEncuentros())
        {
            if (!encuentroTorneo.tieneResultado())
                return true;
        }
        return false;
    }

    private long contarInscripcionesActivas(TorneoInterno torneo)
    {
        long total = 0;
        for (InscripcionTorneo inscripcionTorneo : torneo.getInscripciones())
        {
            if (!inscripcionTorneo.isActiva())
                continue;
            total++;
        }
        return total;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == disciplina || evento.getSource() == modalidad || evento.getSource() == estado)
        {
            refrescar();
            return;
        }
        if (evento.getSource() == iniciar)
        {
            confirmar("Iniciar torneo", "Al iniciar se cierran las inscripciones y los retiros. ¿Continuar?",
                    new Runnable()
                    {
                        @Override
                        public void run()
                        {
                            sesion.iniciarTorneo(torneos.seleccion());
                        }
                    });
            return;
        }
        if (evento.getSource() == externa)
        {
            refrescarSiCambio(dialogos.inscribirExterno(torneos.seleccion()));
            return;
        }
        if (evento.getSource() == encuentro)
        {
            refrescarSiCambio(dialogos.registrarEncuentro(torneos.seleccion()));
            return;
        }
        if (evento.getSource() == resultado)
        {
            refrescarSiCambio(dialogos.registrarResultado(torneos.seleccion()));
            return;
        }
        if (evento.getSource() == finalizar)
        {
            confirmar("Finalizar torneo", "¿Finalizar el torneo seleccionado?", new Runnable()
            {
                @Override
                public void run()
                {
                    sesion.finalizarTorneo(torneos.seleccion());
                }
            });
            return;
        }
        if (evento.getSource() == inscribirme)
        {
            refrescarSiCambio(dialogos.inscribirse(torneos.seleccion()));
            return;
        }
        if (evento.getSource() == retirarme)
        {
            TorneoInterno torneo = torneos.seleccion();
            String mensaje = torneo.getModalidad() == ModalidadTorneo.DOBLES
                    ? "¿Retirar a ambos integrantes de la pareja y liberar el cupo?"
                    : "¿Retirar tu inscripción y liberar el cupo?";
            confirmar("Retirarme del torneo", mensaje, new Runnable()
            {
                @Override
                public void run()
                {
                    sesion.retirarseDeTorneo(torneo);
                }
            });
            return;
        }
        if (evento.getSource() == inscribirEquipo)
        {
            refrescarSiCambio(dialogos.inscribirEquipo(torneos.seleccion()));
            return;
        }
    }
}
