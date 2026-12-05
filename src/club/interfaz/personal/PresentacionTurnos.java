package club.interfaz.personal;

import club.interfaz.deportes.PresentacionDeportiva;
import club.personal.Empleado;
import club.personal.Entrenador;
import club.personal.SolicitudCambioTurno;
import club.personal.Turno;

final class PresentacionTurnos {

    private PresentacionTurnos() { }

    static String intervalo(Turno turno) {
        return PresentacionDeportiva.fecha(turno.getInicio()) + " – " + PresentacionDeportiva.fecha(turno.getFin());
    }

    static String estado(SolicitudCambioTurno solicitud) {
        if (!solicitud.isProcesada()) return "Pendiente";
        return solicitud.isAprobada() ? "Aprobada" : "Rechazada";
    }

    static String cargo(Empleado empleado) {
        return empleado instanceof Entrenador ? "Entrenador" : "Fisioterapeuta";
    }
}
