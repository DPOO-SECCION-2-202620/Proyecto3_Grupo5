package club.interfaz.deportes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import club.competencias.PartidoCompetencia;
import club.entrenamientos.EstadoAsistencia;
import club.partidos.EstadisticaBaloncesto;
import club.partidos.EstadisticaFutbol;
import club.partidos.EstadisticaJugador;
import club.partidos.EstadisticaTenis;
import club.partidos.EstadisticaTenisDeMesa;
import club.partidos.EstadisticaVoleibol;
import club.partidos.Partido;
import club.partidos.PartidoInterno;

public final class PresentacionDeportiva {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private PresentacionDeportiva() { }

    public static String fecha(LocalDateTime fecha) {
        return fecha == null ? "—" : FECHA_HORA.format(fecha);
    }

    public static String fechaPartido(Partido partido) {
        if (partido instanceof PartidoCompetencia oficial) return fecha(oficial.getFecha());
        if (partido instanceof PartidoInterno interno) return fecha(interno.getFecha());
        return "—";
    }

    public static String encuentro(Partido partido) {
        if (partido instanceof PartidoCompetencia oficial) {
            return oficial.getEquipoLocal().getNombre() + " vs. " + oficial.getEquipoVisitante().getNombre();
        }
        if (partido instanceof PartidoInterno interno) {
            return interno.getEquipoLocal().getNombre() + " vs. " + interno.getEquipoVisitante().getNombre();
        }
        return partido.getParticipantes().size() + " participantes";
    }

    public static String estadoAsistencia(EstadoAsistencia estado) {
        return switch (estado) {
            case ASISTIO -> "Asistió";
            case TARDE -> "Llegó tarde";
            case FALTO -> "Faltó";
        };
    }

    public static String estadistica(EstadisticaJugador registro) {
        if (registro instanceof EstadisticaFutbol e) return "Goles " + e.getGoles() + " · Asistencias " + e.getAsistencias()
                + " · Amarillas " + e.getAmarillas() + " · Roja " + (e.isRoja() ? "Sí" : "No");
        if (registro instanceof EstadisticaBaloncesto e) return "Puntos " + e.getPuntos() + " · Rebotes " + e.getRebotes();
        if (registro instanceof EstadisticaVoleibol e) return "Aces " + e.getAces() + " · Bloqueos " + e.getBloqueos();
        if (registro instanceof EstadisticaTenis e) return "Sets " + e.getSetsGanados() + " · Games " + e.getGamesGanados()
                + " · Aces " + e.getAces() + " · Errores no forzados " + e.getErroresNoForzados();
        if (registro instanceof EstadisticaTenisDeMesa e) return "Sets " + e.getSetsGanados() + " · Puntos " + e.getPuntosTotales();
        return "Sin detalle";
    }
}
