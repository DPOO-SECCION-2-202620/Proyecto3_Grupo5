package club.interfaz.entrenamiento;

import java.awt.BorderLayout;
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
import club.usuarios.Usuario;

final class PanelPartidosEntrenador extends JPanel {

    private final SesionActual sesion;
    private final TablaDeportiva<Partido> partidos = new TablaDeportiva<>(p -> new Object[] {
            PresentacionDeportiva.fechaPartido(p), tipo(p), p.getDeporte().getNombre(), PresentacionDeportiva.encuentro(p),
            p instanceof PartidoCompetencia c && c.getMarcadorLocal() != null
                    ? c.getMarcadorLocal() + " – " + c.getMarcadorVisitante() : "—"
    }, "Fecha y hora", "Tipo", "Deporte", "Participantes", "Marcador");
    private final TablaDeportiva<EstadisticaJugador> estadisticas = new TablaDeportiva<>(e -> new Object[] {
            e.getSocio().getEmail(), PresentacionDeportiva.estadistica(e)
    }, "Jugador", "Estadísticas del partido");
    private final JButton registrarEstadistica;
    private final JButton marcador;
    private final JButton suspension;

    PanelPartidosEntrenador(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        Selector<String> deporte = new Selector<>(deportes(), nombre -> nombre);
        Selector<String> tipoPartido = new Selector<>(List.of("Todos", "Interno", "Competencia", "Otro"), nombre -> nombre);
        partidos.control(new JLabel("Deporte"));
        partidos.control(deporte);
        partidos.control(new JLabel("Tipo de partido"));
        partidos.control(tipoPartido);
        Runnable recargar = () -> partidos.cargar(propios().stream().filter(p -> "Todos".equals(deporte.valor())
                || p.getDeporte().getNombre().equals(deporte.valor())).filter(p -> "Todos".equals(tipoPartido.valor())
                || tipo(p).equals(tipoPartido.valor())).toList());
        deporte.addActionListener(e -> recargar.run());
        tipoPartido.addActionListener(e -> recargar.run());

        registrarEstadistica = estadisticas.accion("Registrar estadísticas", this::registrarEstadistica);
        marcador = estadisticas.accion("Registrar marcador", () -> registrarMarcador(recargar));
        suspension = estadisticas.accion("Cumplir suspensión", this::cumplirSuspension);
        partidos.alSeleccionar(this::cargarEstadisticas);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, partidos, estadisticas);
        secciones.setResizeWeight(0.5);
        add(secciones);
        recargar.run();
        cargarEstadisticas();
    }

    private List<Partido> propios() {
        return Partido.getPartidos().stream().filter(p -> p.getEntrenador() == sesion.getUsuarioActual()).toList();
    }

    private List<String> deportes() {
        List<String> nombres = new ArrayList<>(List.of("Todos"));
        nombres.addAll(propios().stream().map(p -> p.getDeporte().getNombre()).distinct().sorted().toList());
        return nombres;
    }

    private static String tipo(Partido partido) {
        if (partido instanceof PartidoCompetencia) return "Competencia";
        if (partido instanceof PartidoInterno) return "Interno";
        return "Otro";
    }

    private void cargarEstadisticas() {
        Partido partido = partidos.seleccion();
        estadisticas.cargar(partido == null ? List.of() : sesion.consultarEstadisticas(partido));
        registrarEstadistica.setEnabled(partido != null && !partido.getParticipantes().isEmpty());
        marcador.setEnabled(partido instanceof PartidoCompetencia oficial && oficial.getMarcadorLocal() == null);
        suspension.setEnabled(partido != null && partido.getParticipantes().stream().anyMatch(s -> s.getSuspensionRestante() > 0));
    }

    private void registrarEstadistica() {
        Partido partido = partidos.seleccion();
        Deporte deporte = partido.getDeporte();
        Selector<Socio> jugador = new Selector<>(partido.getParticipantes(), Usuario::getEmail);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Jugador", jugador);
        List<JSpinner> valores = new ArrayList<>();
        for (String campo : metricas(deporte)) {
            JSpinner valor = cantidad();
            formulario.agregar(campo, valor);
            valores.add(valor);
        }
        JCheckBox roja = new JCheckBox("Recibió tarjeta roja");
        if (deporte instanceof Futbol) formulario.agregar("Expulsión", roja);
        if (formulario.confirmar(this, "Registrar estadísticas · " + deporte.getNombre(), () -> {
            Socio elegido = jugador.requerido("Selecciona un jugador.");
            int[] datos = valores.stream().mapToInt(FormularioDeportivo::valorEntero).toArray();
            sesion.registrarEstadistica(partido, crearEstadistica(deporte, elegido, datos, roja.isSelected()));
        })) cargarEstadisticas();
    }

    private void registrarMarcador(Runnable recargar) {
        PartidoCompetencia partido = (PartidoCompetencia) partidos.seleccion();
        JSpinner local = cantidad();
        JSpinner visitante = cantidad();
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Local · " + partido.getEquipoLocal().getNombre(), local);
        formulario.agregar("Visitante · " + partido.getEquipoVisitante().getNombre(), visitante);
        if (formulario.confirmar(this, "Registrar marcador", () -> sesion.registrarResultado(partido,
                FormularioDeportivo.valorEntero(local), FormularioDeportivo.valorEntero(visitante)))) recargar.run();
    }

    private void cumplirSuspension() {
        Partido partido = partidos.seleccion();
        Selector<Socio> socio = new Selector<>(partido.getParticipantes().stream().filter(s -> s.getSuspensionRestante() > 0).toList(),
                s -> s.getEmail() + " · " + s.getSuspensionRestante() + " pendientes");
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Jugador suspendido", socio);
        if (formulario.confirmar(this, "Registrar partido de suspensión cumplido",
                () -> sesion.cumplirPartidoSuspension(socio.requerido("Selecciona un jugador suspendido.")))) cargarEstadisticas();
    }

    private static List<String> metricas(Deporte deporte) {
        if (deporte instanceof Futbol) return List.of("Goles", "Asistencias", "Tarjetas amarillas");
        if (deporte instanceof Baloncesto) return List.of("Puntos", "Rebotes");
        if (deporte instanceof Voleibol) return List.of("Aces", "Bloqueos");
        if (deporte instanceof Tenis || deporte instanceof Padel) return List.of("Sets ganados", "Games ganados", "Aces", "Errores no forzados");
        if (deporte instanceof TenisDeMesa) return List.of("Sets ganados", "Puntos totales");
        return List.of();
    }

    private static EstadisticaJugador crearEstadistica(Deporte deporte, Socio socio, int[] datos, boolean roja) {
        if (deporte instanceof Futbol) return new EstadisticaFutbol(socio, datos[0], datos[1], datos[2], roja);
        if (deporte instanceof Baloncesto) return new EstadisticaBaloncesto(socio, datos[0], datos[1]);
        if (deporte instanceof Voleibol) return new EstadisticaVoleibol(socio, datos[0], datos[1]);
        if (deporte instanceof Tenis || deporte instanceof Padel) return new EstadisticaTenis(socio, datos[0], datos[1], datos[2], datos[3]);
        if (deporte instanceof TenisDeMesa) return new EstadisticaTenisDeMesa(socio, datos[0], datos[1]);
        throw new IllegalArgumentException("El deporte no admite estadísticas.");
    }

    private static JSpinner cantidad() {
        return FormularioDeportivo.entero(0, 0, Integer.MAX_VALUE);
    }
}
