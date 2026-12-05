package club.interfaz.torneos;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import club.deportes.Categoria;
import club.deportes.Deporte;
import club.deportes.DeporteIndividual;
import club.deportes.Equipo;
import club.deportes.Nivel;
import club.torneos.EstadoTorneo;
import club.torneos.PersonaExterna;
import club.torneos.UnidadParticipacion;
import club.usuarios.Usuario;

final class PresentacionTorneo {

    private PresentacionTorneo() { }

    static String estado(EstadoTorneo estado) {
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case EN_CURSO -> "En curso";
            case FINALIZADO -> "Finalizado";
        };
    }

    static String participante(UnidadParticipacion unidad) {
        return String.join(" / ", unidad.getIntegrantes().stream().map(PresentacionTorneo::integrante).toList());
    }

    private static String integrante(Object integrante) {
        if (integrante instanceof Usuario usuario) return usuario.getEmail();
        if (integrante instanceof Equipo equipo) return equipo.getNombre();
        if (integrante instanceof PersonaExterna externa) return externa.getNombre() + " (externo)";
        return "Participante";
    }

    static String tarifa(double valor) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).format(valor);
    }

    static List<String> categorias(Deporte deporte) {
        if (deporte == null) return List.of();
        Enum<?>[] opciones = deporte instanceof DeporteIndividual ? Nivel.values() : Categoria.values();
        return java.util.Arrays.stream(opciones).map(Enum::name).toList();
    }
}
