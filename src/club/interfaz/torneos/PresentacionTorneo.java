package club.interfaz.torneos;

import java.text.NumberFormat;
import java.util.ArrayList;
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

final class PresentacionTorneo
{

    private PresentacionTorneo()
    {
    }

    static String estado(EstadoTorneo estado)
    {
        if (estado == EstadoTorneo.PENDIENTE)
            return "Pendiente";
        if (estado == EstadoTorneo.EN_CURSO)
            return "En curso";
        return "Finalizado";
    }

    static String participante(UnidadParticipacion unidad)
    {
        return String.join(" / ", nombresIntegrantes(unidad));
    }

    private static String integrante(Object integrante)
    {
        if (integrante instanceof Usuario)
            return ((Usuario) integrante).getEmail();
        if (integrante instanceof Equipo)
            return ((Equipo) integrante).getNombre();
        if (integrante instanceof PersonaExterna)
            return ((PersonaExterna) integrante).getNombre() + " (externo)";
        return "Participante";
    }

    static String tarifa(double valor)
    {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).format(valor);
    }

    static List<String> categorias(Deporte deporte)
    {
        if (deporte == null)
            return List.of();
        Enum<?>[] opciones = deporte instanceof DeporteIndividual ? Nivel.values() : Categoria.values();
        return nombresOpciones(opciones);
    }

    private static List<String> nombresIntegrantes(UnidadParticipacion unidad)
    {
        List<String> resultado = new ArrayList<>();
        for (Object object : unidad.getIntegrantes())
        {
            resultado.add(PresentacionTorneo.integrante(object));
        }
        return resultado;
    }

    private static List<String> nombresOpciones(Enum<?>[] opciones)
    {
        List<String> resultado = new ArrayList<>();
        for (Enum<?> opcion : opciones)
        {
            resultado.add(opcion.name());
        }
        return resultado;
    }
}
