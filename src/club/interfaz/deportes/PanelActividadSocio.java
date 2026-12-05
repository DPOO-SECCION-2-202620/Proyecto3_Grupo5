package club.interfaz.deportes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.entrenamientos.RegistroEntrenamiento;
import club.entrenamientos.SesionEntrenamiento;
import club.partidos.EstadisticaJugador;
import club.usuarios.Socio;

final class PanelActividadSocio extends JTabbedPane
{

    PanelActividadSocio(SesionActual sesion)
    {
        Socio socio = (Socio) sesion.getUsuarioActual();
        TablaDeportiva<SesionEntrenamiento> entrenamientos = new TablaDeportiva<SesionEntrenamiento>(
                "Fecha y hora", "Deporte", "Instalación", "Asistencia", "Calificación", "Comentario")
        {
            @Override
            protected Object[] crearFila(SesionEntrenamiento elemento)
            {
                RegistroEntrenamiento registro = elemento.getRegistros().get(socio);
                return new Object[] { PresentacionDeportiva.fecha(elemento.getFechaHora()),
                        elemento.getDeporte().getNombre(), elemento.getInstalacion().getNombre(),
                        registro == null ? "Pendiente"
                                : PresentacionDeportiva.estadoAsistencia(registro.getEstado()),
                        registro == null ? null : registro.getCalificacion(),
                        registro == null ? "" : registro.getComentario() };
            }
        };
        entrenamientos.cargar(sesionesDelSocio(socio));
        TablaDeportiva<EstadisticaJugador> estadisticas = new TablaDeportiva<EstadisticaJugador>("Fecha y hora",
                "Deporte", "Partido", "Registro")
        {
            @Override
            protected Object[] crearFila(EstadisticaJugador elemento)
            {
                return new Object[] { PresentacionDeportiva.fechaPartido(elemento.getPartido()),
                        elemento.getPartido().getDeporte().getNombre(),
                        PresentacionDeportiva.encuentro(elemento.getPartido()),
                        PresentacionDeportiva.estadistica(elemento) };
            }
        };
        estadisticas.cargar(sesion.consultarEstadisticas(socio));
        addTab("Mis entrenamientos", entrenamientos);
        addTab("Mis estadísticas", estadisticas);
    }

    private List<SesionEntrenamiento> sesionesDelSocio(Socio socio)
    {
        List<SesionEntrenamiento> resultado = new ArrayList<>();
        for (SesionEntrenamiento sesionEntrenamiento : SesionEntrenamiento.getSesiones())
        {
            if (sesionEntrenamiento.getConvocados().contains(socio))
            {
                resultado.add(sesionEntrenamiento);
            }
        }
        resultado.sort(new Comparator<SesionEntrenamiento>()
        {
            @Override
            public int compare(SesionEntrenamiento primero, SesionEntrenamiento segundo)
            {
                return segundo.getFechaHora().compareTo(primero.getFechaHora());
            }
        });
        return resultado;
    }
}
