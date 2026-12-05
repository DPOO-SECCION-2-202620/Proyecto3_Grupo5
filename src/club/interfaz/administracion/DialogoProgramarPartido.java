package club.interfaz.administracion;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import club.acceso.SesionActual;
import club.competencias.Competencia;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.FechaHora;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.personal.Entrenador;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Usuario;

final class DialogoProgramarPartido
{

    private DialogoProgramarPartido()
    {
    }

    static boolean mostrar(Component padre, String titulo, List<Equipo> equipos, SesionActual sesion,
            Competencia competencia)
    {
        List<Equipo> activos = equiposActivos(equipos);
        List<Entrenador> entrenadores = entrenadoresActivos();
        Selector<Equipo> local = new Selector<Equipo>(activos)
        {
            @Override
            protected String describir(Equipo elemento)
            {
                return DialogoProgramarPartido.describirEquipo(elemento);
            }
        };
        Selector<Equipo> visitante = new Selector<Equipo>(List.of())
        {
            @Override
            protected String describir(Equipo elemento)
            {
                return DialogoProgramarPartido.describirEquipo(elemento);
            }
        };
        Selector<Entrenador> entrenador = new Selector<Entrenador>(entrenadores)
        {
            @Override
            protected String describir(Entrenador elemento)
            {
                return elemento.getEmail();
            }
        };
        class FiltrarListener implements ActionListener
        {
            public void filtrar()
            {
                Equipo elegido = local.valor();
                visitante.cargar(
                        elegido == null ? List.of() : visitantesCompatibles(activos, elegido, competencia));
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                filtrar();
            }
        }
        FiltrarListener alFiltrar = new FiltrarListener();
        local.addActionListener(alFiltrar);
        alFiltrar.filtrar();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo local", local);
        formulario.agregar("Equipo visitante", visitante);
        formulario.agregar("Entrenador responsable", entrenador);
        FechaHora inicio = formulario.agregarFechaHora("Partido", LocalDateTime.now().plusHours(1).withMinute(0));
        while (formulario.aceptar(padre, titulo))
        {
            try
            {
                Equipo primero = local.requerido("Selecciona el equipo local.");
                Equipo segundo = visitante.requerido("No hay un equipo visitante compatible.");
                LocalDateTime fecha = inicio.valor();
                Entrenador responsable = entrenador.requerido("Selecciona al entrenador responsable.");
                if (competencia == null)
                    sesion.programarPartidoInterno(primero, segundo, fecha, responsable);
                else
                    sesion.programarPartidoCompetencia(competencia, primero, segundo, fecha, responsable);
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(padre, error);
                continue;
            }
            return true;
        }
        return false;
    }

    private static String describirEquipo(Equipo equipo)
    {
        return equipo.getNombre() + " · " + equipo.getDeporte().getNombre() + " · " + equipo.getCategoria();
    }

    private static List<Entrenador> entrenadoresActivos()
    {
        List<Entrenador> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!usuario.isActivo())
                continue;
            if (usuario instanceof Entrenador)
            {
                resultado.add((Entrenador) usuario);
            }
        }
        resultado.sort(new Comparator<Entrenador>()
        {
            @Override
            public int compare(Entrenador primero, Entrenador segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private static List<Equipo> equiposActivos(List<Equipo> equipos)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : equipos)
        {
            if (!equipo.isActivo())
                continue;
            resultado.add(equipo);
        }
        resultado.sort(new Comparator<Equipo>()
        {
            @Override
            public int compare(Equipo primero, Equipo segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private static List<Equipo> visitantesCompatibles(List<Equipo> activos, Equipo elegido,
            Competencia competencia)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : activos)
        {
            if (equipo == elegido)
                continue;
            if (competencia == null && (equipo.getDeporte() != elegido.getDeporte()
                    || equipo.getCategoria() != elegido.getCategoria()))
                continue;
            resultado.add(equipo);
        }
        return resultado;
    }
}
