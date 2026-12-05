package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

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
import club.deportes.Deporte;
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

final class PanelReservasPracticas extends JPanel {

    private final SesionActual sesion;
    private final Socio socio;
    private final TablaDeportiva<Reserva> reservas = new TablaDeportiva<>(r -> new Object[] {
            r.getInstalacion().getNombre(), PresentacionDeportiva.fecha(r.getFechaHora()), r.getDuracion().toMinutes(),
            r.getModalidad(), r.getResponsable().getEmail(), nombres(r.getParticipantes())
    }, "Instalación", "Fecha y hora", "Minutos", "Modalidad", "Responsable", "Participantes");
    private final TablaDeportiva<PartidoPractica> practicas = new TablaDeportiva<>(p -> new Object[] {
            p.getDeporte().getNombre(), p.getModalidad(), nombres(p.getParticipantes()),
            p.isFinalizado() ? "Finalizado" : "Pendiente"
    }, "Disciplina", "Modalidad", "Participantes", "Estado");

    PanelReservasPracticas(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        socio = (Socio) sesion.getUsuarioActual();
        reservas.accion("Nueva reserva", this::reservar);
        practicas.accion("Registrar práctica", this::registrarPractica);
        JTabbedPane vistas = new JTabbedPane();
        vistas.addTab("Mis reservas", reservas);
        vistas.addTab("Partidos de práctica", practicas);
        add(vistas);
        refrescar();
    }

    private void refrescar() {
        reservas.cargar(Reserva.getReservas().stream().filter(r -> r.getParticipantes().contains(socio))
                .sorted(Comparator.comparing(Reserva::getFechaHora).reversed()).toList());
        practicas.cargar(PartidoPractica.getPartidos().stream().filter(p -> p.getParticipantes().contains(socio)).toList());
    }

    private void reservar() {
        List<Instalacion> instalaciones = Instalacion.getInstalaciones().values().stream()
                .filter(i -> !i.getModalidades().isEmpty()).sorted(Comparator.comparing(Instalacion::getNombre)).toList();
        Selector<Instalacion> instalacion = new Selector<>(instalaciones, Instalacion::getNombre);
        Participantes<Socio> participantes = new Participantes<>(socio);
        participantes.cargar(usuariosActivos().stream().filter(Socio.class::isInstance).map(Socio.class::cast).toList());
        Selector<Modalidad> modalidad = elegirModalidad(instalacion, Instalacion::getModalidades);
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
        if (formulario.confirmar(this, "Nueva reserva", () -> sesion.reservarInstalacion(participantes.seleccion(modalidad),
                instalacion.requerido("Selecciona una instalación."), FormularioDeportivo.fechaHora(dia, hora),
                Duration.ofMinutes(FormularioDeportivo.valorEntero(duracion)), modalidad.valor()))) refrescar();
    }

    private void registrarPractica() {
        Selector<DeporteIndividual> deporte = new Selector<>(sesion.consultarDeportesIndividualesDisponibles().stream()
                .sorted(Comparator.comparing(Deporte::getNombre)).toList(), Deporte::getNombre);
        Selector<Modalidad> modalidad = elegirModalidad(deporte, DeporteIndividual::getModalidades);
        Participantes<Usuario> participantes = new Participantes<>(socio);
        Runnable actualizar = () -> {
            DeporteIndividual elegido = deporte.valor();
            participantes.cargar(elegido == null ? List.of() : usuariosActivos().stream()
                    .filter(u -> u instanceof Entrenador || u instanceof Socio jugador
                            && InscripcionAcademia.estaInscrito(jugador, elegido)).toList());
        };
        deporte.addActionListener(e -> actualizar.run());
        actualizar.run();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Disciplina", deporte);
        formulario.agregar("Modalidad", modalidad);
        formulario.agregar("Otros jugadores", participantes);
        participantes.ajustarCantidad(modalidad);
        if (formulario.confirmar(this, "Registrar partido de práctica", () -> sesion.programarPartidoPractica(
                deporte.requerido("Selecciona una disciplina."), modalidad.requerido("Selecciona una modalidad."),
                participantes.seleccion(modalidad)))) refrescar();
    }

    private List<Usuario> usuariosActivos() {
        return RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(u -> u != socio && u.isActivo()).sorted(Comparator.comparing(Usuario::getEmail)).toList();
    }

    private static <T> Selector<Modalidad> elegirModalidad(Selector<T> actividad, Function<T, List<Modalidad>> opciones) {
        Selector<Modalidad> modalidad = new Selector<>(List.of(), Enum::name);
        Runnable cargar = () -> modalidad.cargar(actividad.valor() == null ? List.of() : opciones.apply(actividad.valor()));
        actividad.addActionListener(e -> cargar.run());
        cargar.run();
        return modalidad;
    }

    private static String nombres(List<? extends Usuario> usuarios) {
        return String.join(", ", usuarios.stream().map(Usuario::getEmail).toList());
    }

    private static final class Participantes<T extends Usuario> extends JPanel {

        private final T responsable;
        private final DefaultListModel<T> modelo = new DefaultListModel<>();
        private final JList<T> lista = new JList<>(modelo);
        private final JLabel indicacion = new JLabel();

        Participantes(T responsable) {
            super(new BorderLayout(0, 4));
            this.responsable = responsable;
            lista.setVisibleRowCount(5);
            lista.setPrototypeCellValue(responsable);
            FormularioDeportivo.mostrarNombres(lista, Usuario::getEmail);
            add(indicacion, BorderLayout.NORTH);
            add(new JScrollPane(lista), BorderLayout.CENTER);
        }

        void cargar(List<? extends T> opciones) {
            modelo.clear();
            modelo.addAll(opciones);
        }

        void ajustarCantidad(Selector<Modalidad> modalidad) {
            Runnable ajustar = () -> {
                lista.clearSelection();
                indicacion.setText(modalidad.valor() == null ? "Selecciona primero la modalidad"
                        : "Selecciona " + cupos(modalidad.valor()) + " aparte de ti");
            };
            modalidad.addActionListener(e -> ajustar.run());
            ajustar.run();
        }

        List<T> seleccion(Selector<Modalidad> selector) {
            Modalidad modalidad = selector.requerido("Selecciona una modalidad.");
            List<T> seleccionados = lista.getSelectedValuesList();
            int cupos = cupos(modalidad);
            if (seleccionados.size() != cupos) throw new IllegalArgumentException("Selecciona exactamente " + cupos + " acompañantes.");
            List<T> participantes = new ArrayList<>();
            participantes.add(responsable);
            participantes.addAll(seleccionados);
            return participantes;
        }

        private static int cupos(Modalidad modalidad) {
            return modalidad == Modalidad.SENCILLOS ? 1 : 3;
        }
    }
}
