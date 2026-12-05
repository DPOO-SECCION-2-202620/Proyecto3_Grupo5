package club.interfaz.deportes;

import java.util.Comparator;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.entrenamientos.RegistroEntrenamiento;
import club.entrenamientos.SesionEntrenamiento;
import club.partidos.EstadisticaJugador;
import club.usuarios.Socio;

final class PanelActividadSocio extends JTabbedPane {

    PanelActividadSocio(SesionActual sesion) {
        Socio socio = (Socio) sesion.getUsuarioActual();
        TablaDeportiva<SesionEntrenamiento> entrenamientos = new TablaDeportiva<>(e -> {
            RegistroEntrenamiento registro = e.getRegistros().get(socio);
            return new Object[] { PresentacionDeportiva.fecha(e.getFechaHora()), e.getDeporte().getNombre(),
                    e.getInstalacion().getNombre(), registro == null ? "Pendiente" : PresentacionDeportiva.estadoAsistencia(registro.getEstado()),
                    registro == null ? null : registro.getCalificacion(), registro == null ? "" : registro.getComentario() };
        }, "Fecha y hora", "Deporte", "Instalación", "Asistencia", "Calificación", "Comentario");
        entrenamientos.cargar(SesionEntrenamiento.getSesiones().stream().filter(e -> e.getConvocados().contains(socio))
                .sorted(Comparator.comparing(SesionEntrenamiento::getFechaHora).reversed()).toList());
        TablaDeportiva<EstadisticaJugador> estadisticas = new TablaDeportiva<>(e -> new Object[] {
                PresentacionDeportiva.fechaPartido(e.getPartido()), e.getPartido().getDeporte().getNombre(),
                PresentacionDeportiva.encuentro(e.getPartido()), PresentacionDeportiva.estadistica(e)
        }, "Fecha y hora", "Deporte", "Partido", "Registro");
        estadisticas.cargar(sesion.consultarEstadisticas(socio));
        addTab("Mis entrenamientos", entrenamientos);
        addTab("Mis estadísticas", estadisticas);
    }
}
