package club.reportes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import club.Inscripciones.InscripcionEquipo;
import club.competencias.Competencia;
import club.competencias.PartidoCompetencia;
import club.deportes.Baloncesto;
import club.deportes.Deporte;
import club.deportes.Equipo;
import club.deportes.Futbol;
import club.deportes.Voleibol;
import club.entrenamientos.EstadoAsistencia;
import club.entrenamientos.RegistroEntrenamiento;
import club.entrenamientos.SesionEntrenamiento;
import club.instalaciones.Reserva;
import club.partidos.EstadisticaBaloncesto;
import club.partidos.EstadisticaFutbol;
import club.partidos.EstadisticaJugador;
import club.partidos.EstadisticaVoleibol;
import club.partidos.Partido;
import club.partidos.PartidoInterno;
import club.torneos.CatalogoTorneos;
import club.torneos.EncuentroTorneo;
import club.torneos.TorneoInterno;
import club.usuarios.Socio;

/**
 * Calcula, a partir de la información que hay en el sistema, los datos que muestran las gráficas
 * del administrador. No dibuja nada: la interfaz solo toma estos resultados y los grafica.
 */
public final class DatosGraficas {

    public enum Resultado { VICTORIA, DERROTA, EMPATE }

    public enum TipoCompetencia {
        TODAS("Todas"), COMPETENCIA_UNIVERSITARIA("Competencias universitarias"),
        TORNEO_INTERNO("Torneos internos"), PARTIDO_INTERNO("Partidos internos");

        private final String texto;
        TipoCompetencia(String texto) { this.texto = texto; }
        @Override public String toString() { return texto; }
    }

    public enum TipoActividad {
        TODAS("Todas"), RESERVAS("Reservas"), ENTRENAMIENTOS("Entrenamientos"), PARTIDOS("Partidos");

        private final String texto;
        TipoActividad(String texto) { this.texto = texto; }
        @Override public String toString() { return texto; }
    }

    private DatosGraficas() { }

    // ------------------------------------------------------------------ Pastel: resultados de temporada

    /**
     * Victorias, derrotas y empates de un equipo en partidos con marcador.
     *
     * @param temporada   año de la temporada, o null para todas
     * @param tipo        TODAS, COMPETENCIA_UNIVERSITARIA o TORNEO_INTERNO
     * @param competencia una competencia universitaria en particular, o null para todas
     */
    public static Map<Resultado, Integer> resultadosEquipo(Equipo equipo, Integer temporada, TipoCompetencia tipo,
            Competencia competencia) {
        Map<Resultado, Integer> conteo = new EnumMap<>(Resultado.class);
        for (Resultado r : Resultado.values()) conteo.put(r, 0);
        if (equipo == null) return conteo;
        if (tipo == TipoCompetencia.TODAS || tipo == TipoCompetencia.COMPETENCIA_UNIVERSITARIA) {
            for (Partido partido : Partido.getPartidos()) {
                if (!(partido instanceof PartidoCompetencia)) continue;
                PartidoCompetencia p = (PartidoCompetencia) partido;
                if (p.getMarcadorLocal() == null || !enTemporada(p.getFecha(), temporada)) continue;
                if (competencia != null && p.getCompetencia() != competencia) continue;
                if (p.getEquipoLocal() == equipo) sumar(conteo, p.getMarcadorLocal(), p.getMarcadorVisitante());
                else if (p.getEquipoVisitante() == equipo) sumar(conteo, p.getMarcadorVisitante(), p.getMarcadorLocal());
            }
        }
        if (tipo == TipoCompetencia.TODAS || tipo == TipoCompetencia.TORNEO_INTERNO) {
            for (TorneoInterno torneo : CatalogoTorneos.getTorneos()) {
                if (!enTemporada(torneo.getFechaInicio(), temporada)) continue;
                for (EncuentroTorneo encuentro : torneo.getEncuentros()) {
                    if (!encuentro.tieneResultado()) continue;
                    if (encuentro.getUnidad1().getIntegrantes().contains(equipo)) {
                        sumar(conteo, encuentro.getPuntaje1(), encuentro.getPuntaje2());
                    } else if (encuentro.getUnidad2().getIntegrantes().contains(equipo)) {
                        sumar(conteo, encuentro.getPuntaje2(), encuentro.getPuntaje1());
                    }
                }
            }
        }
        return conteo;
    }

    /** Años en los que hay partidos de competencia o torneos internos, del más reciente al más antiguo. */
    public static List<Integer> temporadas() {
        TreeSet<Integer> anios = new TreeSet<>(Comparator.reverseOrder());
        for (Partido partido : Partido.getPartidos()) {
            if (partido instanceof PartidoCompetencia && ((PartidoCompetencia) partido).getFecha() != null) {
                anios.add(((PartidoCompetencia) partido).getFecha().getYear());
            }
        }
        for (TorneoInterno torneo : CatalogoTorneos.getTorneos()) {
            if (torneo.getFechaInicio() != null) anios.add(torneo.getFechaInicio().getYear());
        }
        return new ArrayList<>(anios);
    }

    /** Competencias universitarias de un deporte, ordenadas por nombre. */
    public static List<Competencia> competencias(Deporte deporte) {
        List<Competencia> lista = new ArrayList<>();
        for (Competencia c : Competencia.getCompetencias().values()) {
            if (deporte == null || c.getDeporte() == deporte) lista.add(c);
        }
        lista.sort(Comparator.comparing(Competencia::getNombre));
        return lista;
    }

    private static boolean enTemporada(LocalDateTime fecha, Integer temporada) {
        return temporada == null || (fecha != null && fecha.getYear() == temporada);
    }

    private static void sumar(Map<Resultado, Integer> conteo, int propios, int rival) {
        Resultado r = propios > rival ? Resultado.VICTORIA : propios < rival ? Resultado.DERROTA : Resultado.EMPATE;
        conteo.merge(r, 1, Integer::sum);
    }

    // ------------------------------------------------------------------ Barras: rendimiento por jugador

    /** Estadísticas que se registran para el deporte del equipo. */
    public static List<String> estadisticasDisponibles(Deporte deporte) {
        if (deporte instanceof Futbol) return List.of("Goles", "Asistencias", "Tarjetas amarillas");
        if (deporte instanceof Baloncesto) return List.of("Puntos", "Rebotes");
        if (deporte instanceof Voleibol) return List.of("Aces", "Bloqueos");
        return List.of();
    }

    /** Suma de una estadística por cada jugador de la nómina, en los partidos del equipo del tipo pedido. */
    public static Map<String, Double> estadisticaPorJugador(Equipo equipo, String estadistica, TipoCompetencia tipo) {
        Map<String, Double> valores = new LinkedHashMap<>();
        if (equipo == null || estadistica == null) return valores;
        for (Socio socio : nomina(equipo)) valores.put(socio.getEmail(), 0.0);
        for (Partido partido : Partido.getPartidos()) {
            if (!juegaEquipo(partido, equipo, tipo)) continue;
            for (EstadisticaJugador e : partido.getEstadisticas()) {
                if (valores.containsKey(e.getSocio().getEmail())) {
                    valores.merge(e.getSocio().getEmail(), valor(e, estadistica), Double::sum);
                }
            }
        }
        return valores;
    }

    private static boolean juegaEquipo(Partido partido, Equipo equipo, TipoCompetencia tipo) {
        if (partido instanceof PartidoCompetencia) {
            PartidoCompetencia p = (PartidoCompetencia) partido;
            return (tipo == TipoCompetencia.TODAS || tipo == TipoCompetencia.COMPETENCIA_UNIVERSITARIA)
                    && (p.getEquipoLocal() == equipo || p.getEquipoVisitante() == equipo);
        }
        if (partido instanceof PartidoInterno) {
            PartidoInterno p = (PartidoInterno) partido;
            return (tipo == TipoCompetencia.TODAS || tipo == TipoCompetencia.PARTIDO_INTERNO)
                    && (p.getEquipoLocal() == equipo || p.getEquipoVisitante() == equipo);
        }
        return false;
    }

    private static double valor(EstadisticaJugador e, String estadistica) {
        if (e instanceof EstadisticaFutbol) {
            EstadisticaFutbol f = (EstadisticaFutbol) e;
            if (estadistica.equals("Goles")) return f.getGoles();
            if (estadistica.equals("Asistencias")) return f.getAsistencias();
            if (estadistica.equals("Tarjetas amarillas")) return f.getAmarillas();
        }
        if (e instanceof EstadisticaBaloncesto) {
            EstadisticaBaloncesto b = (EstadisticaBaloncesto) e;
            if (estadistica.equals("Puntos")) return b.getPuntos();
            if (estadistica.equals("Rebotes")) return b.getRebotes();
        }
        if (e instanceof EstadisticaVoleibol) {
            EstadisticaVoleibol v = (EstadisticaVoleibol) e;
            if (estadistica.equals("Aces")) return v.getAces();
            if (estadistica.equals("Bloqueos")) return v.getBloqueos();
        }
        return 0;
    }

    // ------------------------------------------------------------------ Líneas: asistencia semanal

    /** Asistencia de los convocados del equipo por semana, hasta la fecha indicada inclusive. */
    public static Map<LocalDate, Double> asistenciaSemanal(Equipo equipo, LocalDate hasta, int semanas) {
        Map<LocalDate, Double> serie = new LinkedHashMap<>();
        if (equipo == null || hasta == null || semanas <= 0) return serie;
        List<Socio> nominaActual = nomina(equipo);
        LocalDate ultimoLunes = hasta.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (int i = semanas - 1; i >= 0; i--) {
            LocalDate lunes = ultimoLunes.minusWeeks(i);
            int registros = 0, presentes = 0;
            for (SesionEntrenamiento sesion : SesionEntrenamiento.getSesiones()) {
                LocalDate dia = sesion.getFechaHora().toLocalDate();
                if (sesion.getDeporte() != equipo.getDeporte() || dia.isBefore(lunes)
                        || !dia.isBefore(lunes.plusWeeks(1)) || dia.isAfter(hasta)) continue;
                Map<Equipo, List<Socio>> convocatoria = sesion.getConvocadosPorEquipo();
                List<Socio> jugadores = convocatoria.getOrDefault(equipo, List.of());
                for (RegistroEntrenamiento registro : sesion.getRegistros().values()) {
                    Socio socio = registro.getSocio();
                    // Los convocados sin equipo asociado provienen de sesiones guardadas con el formato anterior.
                    boolean sinEquipoAsociado = convocatoria.values().stream().noneMatch(lista -> lista.contains(socio));
                    if (!jugadores.contains(socio) && !(sinEquipoAsociado && nominaActual.contains(socio))) continue;
                    registros++;
                    if (registro.getEstado() != EstadoAsistencia.FALTO) presentes++;
                }
            }
            serie.put(lunes, registros == 0 ? null : presentes * 100.0 / registros);
        }
        return serie;
    }

    // ------------------------------------------------------------------ Mapa de calor: horarios

    /**
     * Cuántas actividades (reservas, entrenamientos o partidos) empiezan en cada día de la semana y hora,
     * entre dos fechas. La fila es el día (0 = lunes) y la columna la hora del día (0 a 23).
     *
     * @param deporte deporte o disciplina a contar, o null para todos
     */
    public static int[][] actividadPorHorario(Deporte deporte, TipoActividad tipo, LocalDate desde, LocalDate hasta) {
        int[][] conteo = new int[7][24];
        if (tipo == TipoActividad.TODAS || tipo == TipoActividad.RESERVAS) {
            for (Reserva r : Reserva.getReservas()) {
                Deporte d = r.getInstalacion() == null ? null : r.getInstalacion().getDeporteIndividual();
                contar(conteo, r.getFechaHora(), d, deporte, desde, hasta);
            }
        }
        if (tipo == TipoActividad.TODAS || tipo == TipoActividad.ENTRENAMIENTOS) {
            for (SesionEntrenamiento s : SesionEntrenamiento.getSesiones()) {
                contar(conteo, s.getFechaHora(), s.getDeporte(), deporte, desde, hasta);
            }
        }
        if (tipo == TipoActividad.TODAS || tipo == TipoActividad.PARTIDOS) {
            for (Partido p : Partido.getPartidos()) {
                LocalDateTime fecha = p instanceof PartidoCompetencia ? ((PartidoCompetencia) p).getFecha()
                        : p instanceof PartidoInterno ? ((PartidoInterno) p).getFecha() : null;
                contar(conteo, fecha, p.getDeporte(), deporte, desde, hasta);
            }
        }
        return conteo;
    }

    private static void contar(int[][] conteo, LocalDateTime fecha, Deporte deporteActividad, Deporte filtro,
            LocalDate desde, LocalDate hasta) {
        if (fecha == null || (filtro != null && deporteActividad != filtro)) return;
        LocalDate dia = fecha.toLocalDate();
        if (desde != null && dia.isBefore(desde)) return;
        if (hasta != null && dia.isAfter(hasta)) return;
        conteo[fecha.getDayOfWeek().getValue() - 1][fecha.getHour()]++;
    }

    // ------------------------------------------------------------------ Apoyo

    /** Deportes registrados, ordenados por nombre. */
    public static List<Deporte> deportes(boolean soloConjunto) {
        List<Deporte> deportes = new ArrayList<>();
        for (Deporte d : Deporte.getDeportesRegistrados().values()) {
            if (!soloConjunto || d instanceof club.deportes.DeporteConjunto) deportes.add(d);
        }
        deportes.sort(Comparator.comparing(Deporte::getNombre));
        return deportes;
    }

    /** Equipos registrados de un deporte (o de todos si es null), ordenados por nombre. */
    public static List<Equipo> equipos(Deporte deporte) {
        List<Equipo> equipos = new ArrayList<>();
        for (Equipo e : Equipo.getEquiposRegistrados().values()) {
            if (deporte == null || e.getDeporte() == deporte) equipos.add(e);
        }
        equipos.sort(Comparator.comparing(Equipo::getNombre));
        return equipos;
    }

    private static List<Socio> nomina(Equipo equipo) {
        List<Socio> socios = new ArrayList<>();
        for (InscripcionEquipo inscripcion : equipo.getNomina()) socios.add(inscripcion.getSocio());
        socios.sort(Comparator.comparing(Socio::getEmail));
        return socios;
    }
}
