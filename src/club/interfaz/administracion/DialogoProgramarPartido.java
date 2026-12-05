package club.interfaz.administracion;

import java.awt.Component;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;

import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.FechaHora;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.personal.Entrenador;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Usuario;

final class DialogoProgramarPartido {

    @FunctionalInterface
    interface Programacion {
        void guardar(Equipo local, Equipo visitante, LocalDateTime fecha, Entrenador entrenador);
    }

    private DialogoProgramarPartido() { }

    static boolean mostrar(Component padre, String titulo, List<Equipo> equipos,
            BiPredicate<Equipo, Equipo> compatibles, Programacion programacion) {
        List<Equipo> activos = equipos.stream().filter(Equipo::isActivo).sorted(Comparator.comparing(Equipo::getNombre)).toList();
        List<Entrenador> entrenadores = RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(Usuario::isActivo).filter(Entrenador.class::isInstance).map(Entrenador.class::cast)
                .sorted(Comparator.comparing(Usuario::getEmail)).toList();
        Selector<Equipo> local = new Selector<>(activos, DialogoProgramarPartido::describirEquipo);
        Selector<Equipo> visitante = new Selector<>(List.of(), DialogoProgramarPartido::describirEquipo);
        Selector<Entrenador> entrenador = new Selector<>(entrenadores, Usuario::getEmail);
        Runnable filtrar = () -> {
            Equipo elegido = local.valor();
            visitante.cargar(elegido == null ? List.of() : activos.stream()
                    .filter(e -> e != elegido && compatibles.test(elegido, e)).toList());
        };
        local.addActionListener(e -> filtrar.run());
        filtrar.run();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo local", local);
        formulario.agregar("Equipo visitante", visitante);
        formulario.agregar("Entrenador responsable", entrenador);
        FechaHora inicio = formulario.agregarFechaHora("Partido", LocalDateTime.now().plusHours(1).withMinute(0));
        return formulario.confirmar(padre, titulo, () -> programacion.guardar(
                local.requerido("Selecciona el equipo local."), visitante.requerido("No hay un equipo visitante compatible."),
                inicio.valor(), entrenador.requerido("Selecciona al entrenador responsable.")));
    }

    private static String describirEquipo(Equipo equipo) {
        return equipo.getNombre() + " · " + equipo.getDeporte().getNombre() + " · " + equipo.getCategoria();
    }
}
