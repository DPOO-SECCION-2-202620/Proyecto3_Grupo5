package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
import java.time.Duration;
import java.time.LocalDateTime;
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

final class PanelEntrenamientos extends JPanel {

    private final SesionActual sesion;
    private final TablaDeportiva<SesionEntrenamiento> entrenamientos = new TablaDeportiva<>(e -> new Object[] {
            PresentacionDeportiva.fecha(e.getFechaHora()), e.getDeporte().getNombre(), e.getInstalacion().getNombre(),
            e.getDuracion().toMinutes(), e.getConvocados().size()
    }, "Fecha y hora", "Deporte", "Instalación", "Minutos", "Convocados");
    private final TablaDeportiva<Socio> convocados = new TablaDeportiva<>(socio -> {
        RegistroEntrenamiento registro = entrenamientos.seleccion().getRegistros().get(socio);
        return new Object[] { socio.getEmail(), registro == null ? "Pendiente" : PresentacionDeportiva.estadoAsistencia(registro.getEstado()),
                registro == null ? null : registro.getCalificacion(), registro == null ? "" : registro.getComentario() };
    }, "Convocado", "Asistencia", "Calificación", "Comentario");
    private final JButton agregar;
    private final JButton retirar;
    private final JButton asistencia;

    PanelEntrenamientos(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        entrenamientos.accion("Programar entrenamiento", this::programar);
        agregar = convocados.accion("Agregar convocados", this::agregarConvocados);
        retirar = convocados.accion("Retirar convocado", this::retirarConvocado);
        asistencia = convocados.accion("Registrar asistencia", this::registrarAsistencia);
        entrenamientos.alSeleccionar(this::cargarConvocados);
        convocados.alSeleccionar(this::actualizarAcciones);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, entrenamientos, convocados);
        secciones.setResizeWeight(0.5);
        add(secciones);
        refrescar();
    }

    private void refrescar() {
        entrenamientos.cargar(SesionEntrenamiento.getSesiones().stream()
                .filter(e -> e.getEntrenador() == sesion.getUsuarioActual())
                .sorted(Comparator.comparing(SesionEntrenamiento::getFechaHora).reversed()).toList());
        cargarConvocados();
    }

    private void cargarConvocados() {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        convocados.cargar(elegido == null ? List.of() : elegido.getConvocados());
        actualizarAcciones();
    }

    private void actualizarAcciones() {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio jugador = convocados.seleccion();
        agregar.setEnabled(elegido != null);
        retirar.setEnabled(elegido != null && jugador != null && !elegido.getRegistros().containsKey(jugador));
        asistencia.setEnabled(elegido != null && jugador != null);
    }

    private void programar() {
        Selector<Deporte> deporte = new Selector<>(Deporte.getDeportesRegistrados().values().stream()
                .sorted(Comparator.comparing(Deporte::getNombre)).toList(), Deporte::getNombre);
        Selector<Instalacion> instalacion = new Selector<>(List.of(), Instalacion::getNombre);
        Selector<Equipo> equipo = new Selector<>(List.of(), Equipo::getNombre);
        JList<Socio> socios = listaConvocados();
        DefaultListModel<Socio> modelo = new DefaultListModel<>();
        socios.setModel(modelo);
        JScrollPane lista = new JScrollPane(socios);
        java.awt.CardLayout opciones = new java.awt.CardLayout();
        JPanel candidatos = new JPanel(opciones);
        candidatos.add(equipo, "equipo");
        candidatos.add(lista, "socios");
        Runnable actualizar = () -> {
            Deporte elegido = deporte.valor();
            instalacion.cargar(instalaciones(elegido));
            if (elegido instanceof DeporteIndividual disciplina) {
                modelo.clear();
                modelo.addAll(sociosDe(disciplina, List.of()));
                opciones.show(candidatos, "socios");
            } else {
                equipo.cargar(equiposDe(elegido));
                opciones.show(candidatos, "equipo");
            }
        };
        deporte.addActionListener(e -> actualizar.run());
        actualizar.run();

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
        if (formulario.confirmar(this, "Programar entrenamiento", () -> {
            Deporte elegido = deporte.requerido("Selecciona un deporte.");
            Instalacion lugar = instalacion.requerido("Selecciona una instalación.");
            LocalDateTime fecha = FormularioDeportivo.fechaHora(dia, hora);
            Duration duracion = Duration.ofMinutes(FormularioDeportivo.valorEntero(minutos));
            if (elegido instanceof DeporteConjunto) {
                sesion.programarSesionEntrenamiento(elegido, lugar, fecha, duracion, equipo.requerido("Selecciona un equipo."));
            } else {
                sesion.programarSesionEntrenamiento(elegido, lugar, fecha, duracion, socios.getSelectedValuesList());
            }
        })) refrescar();
    }

    private void agregarConvocados() {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        FormularioDeportivo formulario = new FormularioDeportivo();
        Runnable guardar;
        if (elegido.getDeporte() instanceof DeporteConjunto) {
            Selector<Equipo> equipo = new Selector<>(equiposDe(elegido.getDeporte()), Equipo::getNombre);
            formulario.agregar("Equipo", equipo);
            guardar = () -> sesion.convocarEquipo(elegido, equipo.requerido("Selecciona un equipo."));
        } else {
            JList<Socio> socios = listaConvocados();
            DefaultListModel<Socio> modelo = new DefaultListModel<>();
            modelo.addAll(sociosDe((DeporteIndividual) elegido.getDeporte(), elegido.getConvocados()));
            socios.setModel(modelo);
            formulario.agregar("Jugadores", new JScrollPane(socios));
            guardar = () -> {
                List<Socio> seleccionados = socios.getSelectedValuesList();
                if (seleccionados.isEmpty()) throw new IllegalArgumentException("Selecciona al menos un jugador.");
                sesion.convocarSocios(elegido, seleccionados);
            };
        }
        if (formulario.confirmar(this, "Agregar convocados", guardar)) refrescar();
    }

    private void retirarConvocado() {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio socio = convocados.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Retirar a " + socio.getEmail() + " de la convocatoria?",
                "Retirar convocado", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            sesion.eliminarConvocado(elegido, socio);
            refrescar();
        }
    }

    private void registrarAsistencia() {
        SesionEntrenamiento elegido = entrenamientos.seleccion();
        Socio socio = convocados.seleccion();
        RegistroEntrenamiento anterior = elegido.getRegistros().get(socio);
        Selector<EstadoAsistencia> estado = new Selector<>(Arrays.asList(EstadoAsistencia.values()),
                PresentacionDeportiva::estadoAsistencia);
        if (anterior != null) estado.setSelectedItem(anterior.getEstado());
        Selector<Integer> nota = new Selector<>(List.of(0, 1, 2, 3, 4, 5), n -> n == 0 ? "Sin calificar" : n.toString());
        if (anterior != null && anterior.getCalificacion() != null) nota.setSelectedItem(anterior.getCalificacion());
        JTextField comentario = new JTextField(anterior == null ? "" : anterior.getComentario(), 28);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Asistencia", estado);
        formulario.agregar("Calificación", nota);
        formulario.agregar("Comentario opcional", comentario);
        if (formulario.confirmar(this, "Registrar asistencia · " + socio.getEmail(), () -> sesion.registrarEntrenamiento(
                elegido, socio, estado.valor(), nota.valor() == 0 ? null : nota.valor(), comentario.getText().strip()))) cargarConvocados();
    }

    private static List<Instalacion> instalaciones(Deporte deporte) {
        if (deporte == null) return List.of();
        return Instalacion.getInstalaciones().values().stream()
                .filter(i -> i.getDeporteIndividual() == null || i.getDeporteIndividual().getClass().equals(deporte.getClass()))
                .sorted(Comparator.comparing(Instalacion::getNombre)).toList();
    }

    private static List<Equipo> equiposDe(Deporte deporte) {
        return Equipo.getEquiposRegistrados().values().stream().filter(Equipo::isActivo)
                .filter(e -> e.getDeporte() == deporte && !e.getNomina().isEmpty())
                .sorted(Comparator.comparing(Equipo::getNombre)).toList();
    }

    private static List<Socio> sociosDe(DeporteIndividual deporte, List<Socio> excluidos) {
        return RepositorioUsuarios.getRepositorioUsuarios().values().stream().filter(Usuario::isActivo)
                .filter(Socio.class::isInstance).map(Socio.class::cast)
                .filter(s -> InscripcionAcademia.estaInscrito(s, deporte) && !excluidos.contains(s))
                .sorted(Comparator.comparing(Socio::getEmail)).toList();
    }

    private static JList<Socio> listaConvocados() {
        JList<Socio> socios = new JList<>();
        socios.setVisibleRowCount(5);
        socios.setFixedCellWidth(270);
        FormularioDeportivo.mostrarNombres(socios, Usuario::getEmail);
        return socios;
    }
}
