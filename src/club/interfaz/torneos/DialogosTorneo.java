package club.interfaz.torneos;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.DeporteIndividual;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.FechaHora;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.personal.Empleado;
import club.torneos.EncuentroTorneo;
import club.torneos.InscripcionTorneo;
import club.torneos.ModalidadTorneo;
import club.torneos.PersonaExterna;
import club.torneos.TipoTorneo;
import club.torneos.Torneo;
import club.torneos.TorneoInterno;
import club.torneos.UnidadParticipacion;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class DialogosTorneo
{

    private final Component padre;
    private final SesionActual sesion;

    DialogosTorneo(Component padre, SesionActual sesion)
    {
        this.padre = padre;
        this.sesion = sesion;
    }

    boolean crear()
    {
        Selector<Deporte> deporte = new Selector<Deporte>(deportesPorNombre())
        {
            @Override
            protected String describir(Deporte elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<String> categoria = new Selector<String>(List.of());
        Selector<ModalidadTorneo> modalidad = new Selector<ModalidadTorneo>(List.of());
        Selector<TipoTorneo> tipo = new Selector<TipoTorneo>(Arrays.asList(TipoTorneo.values()));
        Selector<Torneo.Formato> formato = new Selector<Torneo.Formato>(Arrays.asList(Torneo.Formato.values()));
        JSpinner cupos = FormularioDeportivo.entero(8, 2, 64);
        JLabel preferenciales = new JLabel();
        class SugerirCuposListener implements javax.swing.event.ChangeListener
        {
            public void sugerirCupos()
            {
                preferenciales.setText(String.valueOf((int) Math.ceil(((Integer) cupos.getValue()) * 0.20)));
            }

            @Override
            public void stateChanged(javax.swing.event.ChangeEvent evento)
            {
                sugerirCupos();
            }
        }
        SugerirCuposListener alSugerirCupos = new SugerirCuposListener();
        cupos.addChangeListener(alSugerirCupos);
        alSugerirCupos.sugerirCupos();
        JSpinner tarifa = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10_000_000.0, 1.0));
        CardLayout opcionesTarifa = new CardLayout();
        JPanel importe = new JPanel(opcionesTarifa);
        importe.add(new JLabel("Sin costo"), "gratuito");
        importe.add(tarifa, "pago");
        class ActualizarTarifaListener implements ActionListener
        {
            public void actualizarTarifa()
            {
                opcionesTarifa.show(importe, tipo.valor() == TipoTorneo.COMPETITIVO ? "pago" : "gratuito");
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                actualizarTarifa();
            }
        }
        ActualizarTarifaListener alActualizarTarifa = new ActualizarTarifaListener();
        tipo.addActionListener(alActualizarTarifa);
        alActualizarTarifa.actualizarTarifa();
        class ActualizarDeporteListener implements ActionListener
        {
            public void actualizarDeporte()
            {
                categoria.cargar(PresentacionTorneo.categorias(deporte.valor()));
                modalidad.cargar(deporte.valor() instanceof DeporteConjunto ? List.of(ModalidadTorneo.EQUIPOS)
                        : deporte.valor() instanceof DeporteIndividual
                                ? List.of(ModalidadTorneo.INDIVIDUAL, ModalidadTorneo.DOBLES)
                                : List.of());
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                actualizarDeporte();
            }
        }
        ActualizarDeporteListener alActualizarDeporte = new ActualizarDeporteListener();
        deporte.addActionListener(alActualizarDeporte);
        alActualizarDeporte.actualizarDeporte();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Deporte o disciplina", deporte);
        formulario.agregar("Categoría o nivel", categoria);
        formulario.agregar("Modalidad", modalidad);
        formulario.agregar("Cupos", cupos);
        formulario.agregar("Cupos preferenciales", preferenciales);
        formulario.agregar("Tipo de torneo", tipo);
        formulario.agregar("Tarifa de inscripción (COP)", importe);
        formulario.agregar("Formato", formato);
        FechaHora inicio = formulario.agregarFechaHora("Inicio", LocalDateTime.now().plusHours(1).withMinute(0));
        while (formulario.aceptar(padre, "Crear torneo"))
        {
            try
            {
                LocalDateTime fecha = inicio.valor();
                if (fecha.toLocalDate().isBefore(LocalDate.now()))
                    throw new IllegalArgumentException("La fecha no puede ser anterior a hoy.");
                sesion.crearTorneo(deporte.requerido("Selecciona un deporte.").getNombre(),
                        categoria.requerido("Selecciona la categoría o el nivel."),
                        modalidad.requerido("Selecciona una modalidad.").name(),
                        FormularioDeportivo.valorEntero(cupos), tipo.valor(),
                        tipo.valor() == TipoTorneo.COMPETITIVO ? tarifa(tarifa) : 0, formato.valor(), fecha);
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    private static double tarifa(JSpinner campo)
    {
        try
        {
            campo.commitEdit();
        } catch (ParseException error)
        {
            throw new IllegalArgumentException("Ingresa una tarifa válida mayor que cero.");
        }
        double valor = ((Number) campo.getValue()).doubleValue();
        if (!Double.isFinite(valor) || valor <= 0)
            throw new IllegalArgumentException("La tarifa debe ser mayor que cero.");
        return valor;
    }

    boolean inscribirExterno(TorneoInterno torneo)
    {
        JTextField documento = new JTextField(16);
        JTextField nombre = new JTextField(22);
        Selector<String> categoria = new Selector<String>(PresentacionTorneo.categorias(torneo.getDeporte()));
        categoria.setSelectedItem(torneo.getCategoria());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Documento de identidad", documento);
        formulario.agregar("Nombre completo", nombre);
        formulario.agregar("Categoría o nivel", categoria);
        while (formulario.aceptar(padre, "Inscribir persona externa"))
        {
            try
            {
                sesion.inscribirExterno(torneo, new PersonaExterna(documento.getText().strip(),
                        nombre.getText().strip(), categoria.requerido("Selecciona la categoría o el nivel.")));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    boolean inscribirse(TorneoInterno torneo)
    {
        Usuario usuario = sesion.getUsuarioActual();
        boolean dobles = torneo.getModalidad() == ModalidadTorneo.DOBLES;
        List<Usuario> candidatos = dobles ? parejasDisponibles(usuario, torneo) : List.of();
        Selector<Usuario> pareja = new Selector<Usuario>(candidatos)
        {
            @Override
            protected String describir(Usuario elemento)
            {
                return elemento.getEmail();
            }
        };
        JLabel tarifaAplicable = new JLabel();
        class MostrarImporteListener implements ActionListener
        {
            public void mostrarImporte()
            {
                boolean empleado = usuario instanceof Empleado || pareja.valor() instanceof Empleado;
                tarifaAplicable.setText(PresentacionTorneo.tarifa(empleado ? 0 : torneo.getTarifa())
                        + (empleado && torneo.getTipo() == TipoTorneo.COMPETITIVO ? " · Sin premio en efectivo"
                                : ""));
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                mostrarImporte();
            }
        }
        MostrarImporteListener alMostrarImporte = new MostrarImporteListener();
        pareja.addActionListener(alMostrarImporte);
        alMostrarImporte.mostrarImporte();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Participante", new JLabel(usuario.getEmail()));
        if (dobles)
            formulario.agregar("Pareja", pareja);
        formulario.agregar("Tarifa aplicable", tarifaAplicable);
        while (formulario.aceptar(padre, "Inscribirme en el torneo"))
        {
            try
            {
                if (dobles)
                    sesion.inscribirParejaEnTorneo(torneo, pareja.requerido("Selecciona una pareja disponible."));
                else
                    sesion.inscribirEnTorneo(torneo);
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    boolean inscribirEquipo(TorneoInterno torneo)
    {
        List<Equipo> candidatos = equiposCandidatos(torneo);
        Selector<Equipo> equipo = new Selector<Equipo>(candidatos)
        {
            @Override
            protected String describir(Equipo e)
            {
                return e.getNombre() + " · " + e.getNomina().size() + " jugadores";
            }
        };
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo", equipo);
        while (formulario.aceptar(padre, "Inscribir equipo en el torneo"))
        {
            try
            {
                sesion.inscribirEquipoTorneo(torneo,
                        equipo.requerido("No hay equipos disponibles para esta categoría y deporte."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    boolean registrarEncuentro(TorneoInterno torneo)
    {
        List<UnidadParticipacion> unidades = unidadesInscritas(torneo);
        Selector<UnidadParticipacion> primero = new Selector<UnidadParticipacion>(unidades)
        {
            @Override
            protected String describir(UnidadParticipacion elemento)
            {
                return PresentacionTorneo.participante(elemento);
            }
        };
        Selector<UnidadParticipacion> segundo = new Selector<UnidadParticipacion>(List.of())
        {
            @Override
            protected String describir(UnidadParticipacion elemento)
            {
                return PresentacionTorneo.participante(elemento);
            }
        };
        class ActualizarListener implements ActionListener
        {
            public void actualizar()
            {
                segundo.cargar(rivalesDisponibles(unidades, primero));
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                actualizar();
            }
        }
        ActualizarListener alActualizar = new ActualizarListener();
        primero.addActionListener(alActualizar);
        alActualizar.actualizar();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Primer participante", primero);
        formulario.agregar("Segundo participante", segundo);
        while (formulario.aceptar(padre, "Registrar encuentro"))
        {
            try
            {
                sesion.registrarEncuentroTorneo(torneo,
                        primero.requerido("Selecciona el primer participante.").getIntegrantes().get(0),
                        segundo.requerido("Selecciona el segundo participante.").getIntegrantes().get(0));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    boolean registrarResultado(TorneoInterno torneo)
    {
        Selector<EncuentroTorneo> encuentro = new Selector<EncuentroTorneo>(encuentrosPendientes(torneo))
        {
            @Override
            protected String describir(EncuentroTorneo e)
            {
                return PresentacionTorneo.participante(e.getUnidad1()) + " vs. "
                        + PresentacionTorneo.participante(e.getUnidad2());
            }
        };
        JSpinner primero = FormularioDeportivo.entero(0, 0, 999);
        JSpinner segundo = FormularioDeportivo.entero(0, 0, 999);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Encuentro pendiente", encuentro);
        formulario.agregar("Puntaje del primer participante", primero);
        formulario.agregar("Puntaje del segundo participante", segundo);
        while (formulario.aceptar(padre, "Registrar resultado del torneo"))
        {
            try
            {
                sesion.registrarResultadoTorneo(encuentro.requerido("Selecciona un encuentro pendiente."),
                        FormularioDeportivo.valorEntero(primero), FormularioDeportivo.valorEntero(segundo));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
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

    private List<EncuentroTorneo> encuentrosPendientes(TorneoInterno torneo)
    {
        List<EncuentroTorneo> resultado = new ArrayList<>();
        for (EncuentroTorneo encuentroTorneo : torneo.getEncuentros())
        {
            if (encuentroTorneo.tieneResultado())
                continue;
            resultado.add(encuentroTorneo);
        }
        return resultado;
    }

    private List<Equipo> equiposCandidatos(TorneoInterno torneo)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            if (!equipo.isActivo())
                continue;
            if (!(equipo.getDeporte() == torneo.getDeporte()
                    && equipo.getCategoria().name().equalsIgnoreCase(torneo.getCategoria())))
                continue;
            if (torneo.estaInscrito(equipo))
                continue;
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

    private List<UnidadParticipacion> rivalesDisponibles(List<UnidadParticipacion> unidades,
            FormularioDeportivo.Selector<UnidadParticipacion> primero)
    {
        List<UnidadParticipacion> resultado = new ArrayList<>();
        for (UnidadParticipacion unidadParticipacion : unidades)
        {
            if (unidadParticipacion != primero.valor())
            {
                resultado.add(unidadParticipacion);
            }
        }
        return resultado;
    }

    private List<UnidadParticipacion> unidadesInscritas(TorneoInterno torneo)
    {
        List<UnidadParticipacion> resultado = new ArrayList<>();
        for (InscripcionTorneo inscripcionTorneo : torneo.getInscripciones())
        {
            if (!inscripcionTorneo.isActiva())
                continue;
            resultado.add(inscripcionTorneo.getUnidadParticipacion());
        }
        return resultado;
    }

    private List<Usuario> parejasDisponibles(Usuario usuario, TorneoInterno torneo)
    {
        List<Usuario> resultado = new ArrayList<>();
        for (Usuario usuarioActual : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!(usuarioActual != usuario && usuarioActual.isActivo()
                    && (usuarioActual instanceof Socio || usuarioActual instanceof Empleado)))
                continue;
            if (torneo.estaInscrito(usuarioActual))
                continue;
            resultado.add(usuarioActual);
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
}
