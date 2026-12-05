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

public final class PresentacionDeportiva
{

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private PresentacionDeportiva()
    {
    }

    public static String fecha(LocalDateTime fecha)
    {
        return fecha == null ? "—" : FECHA_HORA.format(fecha);
    }

    public static String fechaPartido(Partido partido)
    {
        if (partido instanceof PartidoCompetencia)
            return fecha(((PartidoCompetencia) partido).getFecha());
        if (partido instanceof PartidoInterno)
            return fecha(((PartidoInterno) partido).getFecha());
        return "—";
    }

    public static String encuentro(Partido partido)
    {
        if (partido instanceof PartidoCompetencia)
        {
            PartidoCompetencia oficial = (PartidoCompetencia) partido;
            return oficial.getEquipoLocal().getNombre() + " vs. " + oficial.getEquipoVisitante().getNombre();
        }
        if (partido instanceof PartidoInterno)
        {
            PartidoInterno interno = (PartidoInterno) partido;
            return interno.getEquipoLocal().getNombre() + " vs. " + interno.getEquipoVisitante().getNombre();
        }
        return partido.getParticipantes().size() + " participantes";
    }

    public static String estadoAsistencia(EstadoAsistencia estado)
    {
        if (estado == EstadoAsistencia.ASISTIO)
            return "Asistió";
        if (estado == EstadoAsistencia.TARDE)
            return "Llegó tarde";
        return "Faltó";
    }

    public static String estadistica(EstadisticaJugador registro)
    {
        if (registro instanceof EstadisticaFutbol)
            return "Goles " + ((EstadisticaFutbol) registro).getGoles() + " · Asistencias "
                    + ((EstadisticaFutbol) registro).getAsistencias() + " · Amarillas "
                    + ((EstadisticaFutbol) registro).getAmarillas() + " · Roja "
                    + (((EstadisticaFutbol) registro).isRoja() ? "Sí" : "No");
        if (registro instanceof EstadisticaBaloncesto)
            return "Puntos " + ((EstadisticaBaloncesto) registro).getPuntos() + " · Rebotes "
                    + ((EstadisticaBaloncesto) registro).getRebotes();
        if (registro instanceof EstadisticaVoleibol)
            return "Aces " + ((EstadisticaVoleibol) registro).getAces() + " · Bloqueos "
                    + ((EstadisticaVoleibol) registro).getBloqueos();
        if (registro instanceof EstadisticaTenis)
            return "Sets " + ((EstadisticaTenis) registro).getSetsGanados() + " · Games "
                    + ((EstadisticaTenis) registro).getGamesGanados() + " · Aces "
                    + ((EstadisticaTenis) registro).getAces() + " · Errores no forzados "
                    + ((EstadisticaTenis) registro).getErroresNoForzados();
        if (registro instanceof EstadisticaTenisDeMesa)
            return "Sets " + ((EstadisticaTenisDeMesa) registro).getSetsGanados() + " · Puntos "
                    + ((EstadisticaTenisDeMesa) registro).getPuntosTotales();
        return "Sin detalle";
    }
}
