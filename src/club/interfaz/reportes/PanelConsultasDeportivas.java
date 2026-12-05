package club.interfaz.reportes;

import java.awt.BorderLayout;
import java.awt.Color;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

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

final class PanelConsultasDeportivas extends JTabbedPane {

    private final SesionActual sesion;
    private final List<Runnable> consultas = new ArrayList<>();

    PanelConsultasDeportivas(SesionActual sesion) {
        this.sesion = sesion;
        agregarResultados();
        agregarAsistencias();
        agregarRankings();
        agregarReservas();
        agregarSesiones();
        addChangeListener(e -> refrescar());
        refrescar();
    }

    void refrescar() {
        int indice = getSelectedIndex();
        if (indice >= 0) consultas.get(indice).run();
    }

    private void agregarResultados() {
        TablaDeportiva<Partido> tabla = new TablaDeportiva<>(p -> new Object[] {
                PresentacionDeportiva.fechaPartido(p), p.getDeporte().getNombre(), competicion(p),
                PresentacionDeportiva.encuentro(p), p.getEntrenador().getEmail(), marcador(p)
        }, "Fecha y hora", "Deporte", "Competencia o tipo", "Participantes", "Entrenador", "Marcador");
        Filtro<Deporte> deporte = new Filtro<>(tabla, "Deporte", PanelConsultasDeportivas::deportes, Deporte::getNombre);
        Filtro<Equipo> equipo = new Filtro<>(tabla, "Equipo", () -> Equipo.getEquiposRegistrados().values().stream()
                .sorted(Comparator.comparing(Equipo::getNombre)).toList(), Equipo::getNombre);
        Filtro<Competencia> competencia = new Filtro<>(tabla, "Competencia", () -> Competencia.getCompetencias().values().stream()
                .sorted(Comparator.comparing(Competencia::getNombre)).toList(), Competencia::getNombre);
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Resultados de partidos", tabla, fechas, () -> tabla.cargar(sesion.generarReporteDeportivo().getResultados().stream()
                .filter(p -> deporte.incluye(p.getDeporte()) && incluyeEquipo(p, equipo.valor()))
                .filter(p -> competencia.incluye(p instanceof PartidoCompetencia oficial ? oficial.getCompetencia() : null))
                .filter(p -> fechas.incluye(fechaPartido(p))).toList()), deporte, equipo, competencia);
    }

    private void agregarAsistencias() {
        TablaDeportiva<RegistroEntrenamiento> tabla = new TablaDeportiva<>(r -> new Object[] {
                PresentacionDeportiva.fecha(r.getSesion().getFechaHora()), r.getSesion().getDeporte().getNombre(),
                r.getSocio().getEmail(), PresentacionDeportiva.estadoAsistencia(r.getEstado()), r.getCalificacion(), r.getComentario()
        }, "Fecha y hora", "Deporte", "Jugador", "Asistencia", "Calificación", "Comentario");
        Filtro<Deporte> deporte = new Filtro<>(tabla, "Deporte", PanelConsultasDeportivas::deportes, Deporte::getNombre);
        Filtro<Socio> socio = new Filtro<>(tabla, "Jugador", () -> usuarios(Socio.class), Usuario::getEmail);
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Registros de asistencia", tabla, fechas, () -> tabla.cargar(sesion.generarReporteDeportivo().getAsistencias().stream()
                .filter(r -> deporte.incluye(r.getSesion().getDeporte()) && socio.incluye(r.getSocio()))
                .filter(r -> fechas.incluye(r.getSesion().getFechaHora()))
                .sorted(Comparator.comparing((RegistroEntrenamiento r) -> r.getSesion().getFechaHora()).reversed()
                        .thenComparing(r -> r.getSocio().getEmail())).toList()), deporte, socio);
    }

    private void agregarRankings() {
        TablaDeportiva<InscripcionAcademia> tabla = new TablaDeportiva<>(i -> new Object[] {
                i.getDeporte().getNombre(), i.getSocio().getEmail(), i.getNivel(), i.getElo()
        }, "Disciplina", "Jugador", "Nivel", "Puntaje ELO");
        Filtro<DeporteIndividual> deporte = new Filtro<>(tabla, "Disciplina", () -> deportes().stream()
                .filter(DeporteIndividual.class::isInstance).map(DeporteIndividual.class::cast).toList(), Deporte::getNombre);
        Filtro<Nivel> nivel = new Filtro<>(tabla, "Nivel", () -> Arrays.asList(Nivel.values()), Enum::name);
        agregarConsulta("Rankings individuales", tabla, null, () -> tabla.cargar(sesion.generarReporteDeportivo().getRankings().stream()
                .filter(i -> deporte.incluye(i.getDeporte()) && nivel.incluye(i.getNivel()))
                .sorted(Comparator.comparingDouble(InscripcionAcademia::getElo).reversed().thenComparing(i -> i.getSocio().getEmail())).toList()), deporte, nivel);
    }

    private void agregarReservas() {
        TablaDeportiva<Reserva> tabla = new TablaDeportiva<>(r -> new Object[] {
                PresentacionDeportiva.fecha(r.getFechaHora()), r.getInstalacion().getNombre(), r.getModalidad(),
                r.getResponsable().getEmail(), r.getCantidadJugadores(), r.getDuracion().toMinutes()
        }, "Fecha y hora", "Instalación", "Modalidad", "Responsable", "Jugadores", "Minutos");
        Filtro<Instalacion> instalacion = new Filtro<>(tabla, "Instalación", () -> Instalacion.getInstalaciones().values().stream()
                .sorted(Comparator.comparing(Instalacion::getNombre)).toList(), Instalacion::getNombre);
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Historial de reservas", tabla, fechas, () -> tabla.cargar(sesion.consultarReservasAdministrativas().stream()
                .filter(r -> instalacion.incluye(r.getInstalacion()) && fechas.incluye(r.getFechaHora()))
                .sorted(Comparator.comparing(Reserva::getFechaHora).reversed()).toList()), instalacion);
    }

    private void agregarSesiones() {
        TablaDeportiva<SesionEntrenamiento> tabla = new TablaDeportiva<>(s -> new Object[] {
                PresentacionDeportiva.fecha(s.getFechaHora()), s.getDeporte().getNombre(), s.getInstalacion().getNombre(),
                s.getEntrenador().getEmail(), s.getConvocados().size(), s.getDuracion().toMinutes()
        }, "Fecha y hora", "Deporte", "Instalación", "Entrenador", "Convocados", "Minutos");
        Filtro<Deporte> deporte = new Filtro<>(tabla, "Deporte", PanelConsultasDeportivas::deportes, Deporte::getNombre);
        Filtro<Entrenador> entrenador = new Filtro<>(tabla, "Entrenador", () -> usuarios(Entrenador.class), Usuario::getEmail);
        FiltroFechas fechas = new FiltroFechas(tabla);
        agregarConsulta("Sesiones de entrenamiento", tabla, fechas, () -> tabla.cargar(sesion.consultarSesionesAdministrativas().stream()
                .filter(s -> deporte.incluye(s.getDeporte()) && entrenador.incluye(s.getEntrenador()) && fechas.incluye(s.getFechaHora()))
                .sorted(Comparator.comparing(SesionEntrenamiento::getFechaHora).reversed()).toList()), deporte, entrenador);
    }

    private void agregarConsulta(String titulo, TablaDeportiva<?> tabla, FiltroFechas fechas, Runnable consultar, Filtro<?>... filtros) {
        JLabel mensaje = new JLabel();
        mensaje.setForeground(new Color(0x9C2929));
        mensaje.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 12, 12));
        mensaje.setVisible(false);
        JPanel consulta = new JPanel(new BorderLayout());
        consulta.add(tabla, BorderLayout.CENTER);
        consulta.add(mensaje, BorderLayout.SOUTH);
        Runnable actualizar = () -> {
            try {
                if (fechas != null) fechas.validar();
                for (Filtro<?> filtro : filtros) filtro.recargar();
                consultar.run();
                mensaje.setVisible(false);
            } catch (IllegalArgumentException error) {
                tabla.cargar(List.of());
                mensaje.setText(error.getMessage());
                mensaje.setVisible(true);
            }
        };
        tabla.accion("Aplicar filtros", actualizar);
        consultas.add(actualizar);
        addTab(titulo, consulta);
    }

    private static LocalDateTime fechaPartido(Partido partido) {
        if (partido instanceof PartidoInterno interno) return interno.getFecha();
        if (partido instanceof PartidoCompetencia oficial) return oficial.getFecha();
        return null;
    }

    private static String competicion(Partido partido) {
        if (partido instanceof PartidoCompetencia oficial) return oficial.getCompetencia().getNombre();
        return partido instanceof PartidoInterno ? "Partido interno" : "Otro evento";
    }

    private static String marcador(Partido partido) {
        if (!(partido instanceof PartidoCompetencia oficial)) return "—";
        return oficial.getMarcadorLocal() == null ? "Pendiente" : oficial.getMarcadorLocal() + " – " + oficial.getMarcadorVisitante();
    }

    private static boolean incluyeEquipo(Partido partido, Equipo equipo) {
        if (equipo == null) return true;
        if (partido instanceof PartidoInterno interno) return equipo == interno.getEquipoLocal() || equipo == interno.getEquipoVisitante();
        return partido instanceof PartidoCompetencia oficial && (equipo == oficial.getEquipoLocal() || equipo == oficial.getEquipoVisitante());
    }

    private static List<Deporte> deportes() {
        return Deporte.getDeportesRegistrados().values().stream().sorted(Comparator.comparing(Deporte::getNombre)).toList();
    }

    private static <T extends Usuario> List<T> usuarios(Class<T> tipo) {
        return RepositorioUsuarios.getRepositorioUsuarios().values().stream().filter(tipo::isInstance).map(tipo::cast)
                .sorted(Comparator.comparing(Usuario::getEmail)).toList();
    }

    private record OpcionFiltro<T>(T valor, String etiqueta) { }

    private static final class Filtro<T> {
        private final Selector<OpcionFiltro<T>> selector = new Selector<>(List.of(), OpcionFiltro::etiqueta);
        private final Supplier<List<T>> opciones;
        private final Function<T, String> nombre;

        Filtro(TablaDeportiva<?> tabla, String etiqueta, Supplier<List<T>> opciones, Function<T, String> nombre) {
            this.opciones = opciones;
            this.nombre = nombre;
            selector.setPrototypeDisplayValue(new OpcionFiltro<>(null, "Seleccionar filtro"));
            JLabel rotulo = new JLabel(etiqueta);
            rotulo.setLabelFor(selector);
            tabla.control(rotulo);
            tabla.control(selector);
        }

        void recargar() {
            OpcionFiltro<T> seleccion = selector.valor();
            List<OpcionFiltro<T>> valores = new ArrayList<>();
            valores.add(new OpcionFiltro<>(null, "Cualquiera"));
            opciones.get().forEach(valor -> valores.add(new OpcionFiltro<>(valor, nombre.apply(valor))));
            selector.cargar(valores);
            if (seleccion != null && valores.contains(seleccion)) selector.setSelectedItem(seleccion);
        }

        T valor() { return selector.valor().valor(); }

        boolean incluye(T valor) { return valor() == null || valor().equals(valor); }
    }

    private static final class FiltroFechas {
        private final JTextField desde = new JTextField(8);
        private final JTextField hasta = new JTextField(8);
        private LocalDate inicio;
        private LocalDate fin;

        FiltroFechas(TablaDeportiva<?> tabla) {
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

        void validar() {
            inicio = desde.getText().isBlank() ? null : FormularioDeportivo.fecha(desde);
            fin = hasta.getText().isBlank() ? null : FormularioDeportivo.fecha(hasta);
            if (inicio != null && fin != null && inicio.isAfter(fin)) {
                throw new IllegalArgumentException("La fecha inicial debe ser anterior o igual a la fecha final.");
            }
        }

        boolean incluye(LocalDateTime fecha) {
            if (inicio == null && fin == null) return true;
            if (fecha == null) return false;
            LocalDate dia = fecha.toLocalDate();
            return (inicio == null || !dia.isBefore(inicio)) && (fin == null || !dia.isAfter(fin));
        }
    }
}
