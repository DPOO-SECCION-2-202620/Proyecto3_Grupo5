package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.competencias.Competencia;
import club.competencias.PartidoCompetencia;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;

final class PanelCompetencias extends JPanel {

    private final SesionActual sesion;
    private final TablaDeportiva<Competencia> competencias = new TablaDeportiva<>(c -> new Object[] {
            c.getNombre(), c.getEntidadOrganizadora(), c.getAnio() + " · " + c.getTemporada(), c.getDeporte().getNombre(),
            c.getFormato(), c.getCategoriasPermitidas().stream().map(Enum::name).collect(Collectors.joining(", ")),
            c.getMinimoJugadores()
    }, "Competencia", "Organizador", "Temporada", "Deporte", "Formato", "Categorías", "Mínimo habilitados");
    private final TablaDeportiva<Equipo> equipos = new TablaDeportiva<>(e -> new Object[] {
            e.getNombre(), e.getCategoria(), competencias.seleccion().getPuntos(e), e.isActivo() ? "Activo" : "Dado de baja"
    }, "Equipo inscrito", "Categoría", "Puntos", "Estado");
    private final TablaDeportiva<PartidoCompetencia> partidos = new TablaDeportiva<>(p -> new Object[] {
            PresentacionDeportiva.fecha(p.getFecha()), p.getEquipoLocal().getNombre(), p.getEquipoVisitante().getNombre(),
            p.getEntrenador().getEmail(), p.getMarcadorLocal() == null ? "Pendiente" : p.getMarcadorLocal() + " – " + p.getMarcadorVisitante()
    }, "Fecha y hora", "Equipo local", "Equipo visitante", "Entrenador", "Marcador");
    private final JButton inscribir;
    private final JButton programar;

    PanelCompetencias(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        inscribir = competencias.accion("Inscribir equipo", this::inscribir);
        programar = competencias.accion("Programar partido oficial", this::programar);
        competencias.alSeleccionar(this::actualizarDetalle);
        JTabbedPane detalle = new JTabbedPane();
        detalle.addTab("Equipos inscritos y posiciones", equipos);
        detalle.addTab("Partidos oficiales", partidos);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, competencias, detalle);
        secciones.setResizeWeight(0.46);
        add(secciones);
        refrescar();
    }

    void refrescar() {
        competencias.cargar(Competencia.getCompetencias().values().stream()
                .sorted(Comparator.comparing(Competencia::getNombre)).toList());
        actualizarDetalle();
    }

    private void actualizarDetalle() {
        Competencia competencia = competencias.seleccion();
        equipos.cargar(competencia == null ? List.of() : competencia.getTablaPosiciones());
        partidos.cargar(competencia == null ? List.of() : competencia.getPartidos().stream()
                .sorted(Comparator.comparing(PartidoCompetencia::getFecha)).toList());
        inscribir.setEnabled(competencia != null);
        programar.setEnabled(competencia != null && competencia.getEquipos().stream().filter(Equipo::isActivo).count() >= 2);
    }

    private void inscribir() {
        Competencia competencia = competencias.seleccion();
        List<Equipo> candidatos = Equipo.getEquiposRegistrados().values().stream().filter(Equipo::isActivo)
                .filter(e -> e.getDeporte() == competencia.getDeporte() && !competencia.getEquipos().contains(e))
                .sorted(Comparator.comparing(Equipo::getNombre)).toList();
        Selector<Equipo> equipo = new Selector<>(candidatos, e -> e.getNombre() + " · " + e.getCategoria()
                + " · " + e.getJugadoresHabilitados().size() + " habilitados");
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Equipo", equipo);
        if (formulario.confirmar(this, "Inscribir equipo · " + competencia.getNombre(), () -> sesion.inscribirEquipoCompetencia(
                competencia, equipo.requerido("No hay equipos disponibles para esta competencia.")))) actualizarDetalle();
    }

    private void programar() {
        Competencia competencia = competencias.seleccion();
        if (DialogoProgramarPartido.mostrar(this, "Programar partido oficial", competencia.getEquipos(), (local, visitante) -> true,
                (local, visitante, fecha, entrenador) -> sesion.programarPartidoCompetencia(competencia, local, visitante, fecha, entrenador))) actualizarDetalle();
    }
}
