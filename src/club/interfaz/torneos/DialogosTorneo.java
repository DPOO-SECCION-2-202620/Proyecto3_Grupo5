package club.interfaz.torneos;

import java.awt.Component;
import java.awt.CardLayout;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

final class DialogosTorneo {

    private final Component padre;
    private final SesionActual sesion;

    DialogosTorneo(Component padre, SesionActual sesion) {
        this.padre = padre;
        this.sesion = sesion;
    }

    boolean crear() {
        Selector<Deporte> deporte = new Selector<>(Deporte.getDeportesRegistrados().values().stream()
                .sorted(Comparator.comparing(Deporte::getNombre)).toList(), Deporte::getNombre);
        Selector<String> categoria = new Selector<>(List.of(), texto -> texto);
        Selector<ModalidadTorneo> modalidad = new Selector<>(List.of(), Enum::name);
        Selector<TipoTorneo> tipo = new Selector<>(Arrays.asList(TipoTorneo.values()), Enum::name);
        Selector<Torneo.Formato> formato = new Selector<>(Arrays.asList(Torneo.Formato.values()), Enum::name);
        JSpinner cupos = FormularioDeportivo.entero(8, 2, 64);
        JLabel preferenciales = new JLabel();
        Runnable sugerirCupos = () -> preferenciales.setText(String.valueOf((int) Math.ceil(((Integer) cupos.getValue()) * 0.20)));
        cupos.addChangeListener(e -> sugerirCupos.run());
        sugerirCupos.run();
        JSpinner tarifa = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10_000_000.0, 1.0));
        CardLayout opcionesTarifa = new CardLayout();
        JPanel importe = new JPanel(opcionesTarifa);
        importe.add(new JLabel("Sin costo"), "gratuito");
        importe.add(tarifa, "pago");
        Runnable actualizarTarifa = () -> opcionesTarifa.show(importe, tipo.valor() == TipoTorneo.COMPETITIVO ? "pago" : "gratuito");
        tipo.addActionListener(e -> actualizarTarifa.run());
        actualizarTarifa.run();
        Runnable actualizarDeporte = () -> {
            categoria.cargar(PresentacionTorneo.categorias(deporte.valor()));
            modalidad.cargar(deporte.valor() instanceof DeporteConjunto ? List.of(ModalidadTorneo.EQUIPOS)
                    : deporte.valor() instanceof DeporteIndividual ? List.of(ModalidadTorneo.INDIVIDUAL, ModalidadTorneo.DOBLES) : List.of());
        };
        deporte.addActionListener(e -> actualizarDeporte.run());
        actualizarDeporte.run();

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
        return formulario.confirmar(padre, "Crear torneo", () -> {
            LocalDateTime fecha = inicio.valor();
            if (fecha.toLocalDate().isBefore(LocalDate.now())) throw new IllegalArgumentException("La fecha no puede ser anterior a hoy.");
            sesion.crearTorneo(deporte.requerido("Selecciona un deporte.").getNombre(),
                    categoria.requerido("Selecciona la categoría o el nivel."), modalidad.requerido("Selecciona una modalidad.").name(),
                    FormularioDeportivo.valorEntero(cupos), tipo.valor(), tipo.valor() == TipoTorneo.COMPETITIVO ? tarifa(tarifa) : 0,
                    formato.valor(), fecha);
        });
    }

    private static double tarifa(JSpinner campo) {
        try {
            campo.commitEdit();
        } catch (ParseException error) {
            throw new IllegalArgumentException("Ingresa una tarifa válida mayor que cero.");
        }
        double valor = ((Number) campo.getValue()).doubleValue();
        if (!Double.isFinite(valor) || valor <= 0) throw new IllegalArgumentException("La tarifa debe ser mayor que cero.");
        return valor;
    }

    boolean inscribirExterno(TorneoInterno torneo) {
        JTextField documento = new JTextField(16);
        JTextField nombre = new JTextField(22);
        Selector<String> categoria = new Selector<>(PresentacionTorneo.categorias(torneo.getDeporte()), texto -> texto);
        categoria.setSelectedItem(torneo.getCategoria());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Documento de identidad", documento);
        formulario.agregar("Nombre completo", nombre);
        formulario.agregar("Categoría o nivel", categoria);
        return formulario.confirmar(padre, "Inscribir persona externa", () -> sesion.inscribirExterno(torneo,
                new PersonaExterna(documento.getText().strip(), nombre.getText().strip(), categoria.requerido("Selecciona la categoría o el nivel."))));
    }

    boolean inscribirse(TorneoInterno torneo) {
        Usuario usuario = sesion.getUsuarioActual();
        boolean dobles = torneo.getModalidad() == ModalidadTorneo.DOBLES;
        List<Usuario> candidatos = dobles ? RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(u -> u != usuario && u.isActivo() && (u instanceof Socio || u instanceof Empleado))
                .filter(u -> !torneo.estaInscrito(u)).sorted(Comparator.comparing(Usuario::getEmail)).toList() : List.of();
        Selector<Usuario> pareja = new Selector<>(candidatos, Usuario::getEmail);
        JLabel tarifaAplicable = new JLabel();
        Runnable mostrarImporte = () -> {
            boolean empleado = usuario instanceof Empleado || pareja.valor() instanceof Empleado;
            tarifaAplicable.setText(PresentacionTorneo.tarifa(empleado ? 0 : torneo.getTarifa())
                    + (empleado && torneo.getTipo() == TipoTorneo.COMPETITIVO ? " · Sin premio en efectivo" : ""));
        };
        pareja.addActionListener(e -> mostrarImporte.run());
        mostrarImporte.run();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Participante", new JLabel(usuario.getEmail()));
        if (dobles) formulario.agregar("Pareja", pareja);
        formulario.agregar("Tarifa aplicable", tarifaAplicable);
        return formulario.confirmar(padre, "Inscribirme en el torneo", () -> {
            if (dobles) sesion.inscribirParejaEnTorneo(torneo, pareja.requerido("Selecciona una pareja disponible."));
            else sesion.inscribirEnTorneo(torneo);
        });
    }

    boolean inscribirEquipo(TorneoInterno torneo) {
        List<Equipo> candidatos = Equipo.getEquiposRegistrados().values().stream().filter(Equipo::isActivo)
                .filter(e -> e.getDeporte() == torneo.getDeporte() && e.getCategoria().name().equalsIgnoreCase(torneo.getCategoria()))
                .filter(e -> !torneo.estaInscrito(e)).sorted(Comparator.comparing(Equipo::getNombre)).toList();
        Selector<Equipo> equipo = new Selector<>(candidatos, e -> e.getNombre() + " · " + e.getNomina().size() + " jugadores");
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo", equipo);
        return formulario.confirmar(padre, "Inscribir equipo en el torneo", () -> sesion.inscribirEquipoTorneo(torneo,
                equipo.requerido("No hay equipos disponibles para esta categoría y deporte.")));
    }

    boolean registrarEncuentro(TorneoInterno torneo) {
        List<UnidadParticipacion> unidades = torneo.getInscripciones().stream().filter(InscripcionTorneo::isActiva)
                .map(InscripcionTorneo::getUnidadParticipacion).toList();
        Selector<UnidadParticipacion> primero = new Selector<>(unidades, PresentacionTorneo::participante);
        Selector<UnidadParticipacion> segundo = new Selector<>(List.of(), PresentacionTorneo::participante);
        Runnable actualizar = () -> segundo.cargar(unidades.stream().filter(u -> u != primero.valor()).toList());
        primero.addActionListener(e -> actualizar.run());
        actualizar.run();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Primer participante", primero);
        formulario.agregar("Segundo participante", segundo);
        return formulario.confirmar(padre, "Registrar encuentro", () -> sesion.registrarEncuentroTorneo(torneo,
                primero.requerido("Selecciona el primer participante.").getIntegrantes().get(0),
                segundo.requerido("Selecciona el segundo participante.").getIntegrantes().get(0)));
    }

    boolean registrarResultado(TorneoInterno torneo) {
        Selector<EncuentroTorneo> encuentro = new Selector<>(torneo.getEncuentros().stream().filter(e -> !e.tieneResultado()).toList(),
                e -> PresentacionTorneo.participante(e.getUnidad1()) + " vs. " + PresentacionTorneo.participante(e.getUnidad2()));
        JSpinner primero = FormularioDeportivo.entero(0, 0, 999);
        JSpinner segundo = FormularioDeportivo.entero(0, 0, 999);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Encuentro pendiente", encuentro);
        formulario.agregar("Puntaje del primer participante", primero);
        formulario.agregar("Puntaje del segundo participante", segundo);
        return formulario.confirmar(padre, "Registrar resultado del torneo", () -> sesion.registrarResultadoTorneo(
                encuentro.requerido("Selecciona un encuentro pendiente."), FormularioDeportivo.valorEntero(primero),
                FormularioDeportivo.valorEntero(segundo)));
    }
}
