package club.interfaz.deportes;

import java.util.Comparator;
import java.util.List;

import javax.swing.JSplitPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;

import club.Inscripciones.InscripcionAcademia;
import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.deportes.DeporteIndividual;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;

final class PanelAcademias extends JPanel {

    private final SesionActual sesion;
    private final Selector<DeporteIndividual> disciplina;
    private final TablaDeportiva<InscripcionAcademia> academias = new TablaDeportiva<>(i -> new Object[] {
            i.getDeporte().getNombre(), i.getNivel(), i.getElo()
    }, "Mi academia", "Nivel", "Puntaje ELO");

    private record Puesto(int posicion, InscripcionAcademia inscripcion) { }

    private final TablaDeportiva<Puesto> ranking = new TablaDeportiva<>(p -> new Object[] {
            p.posicion(), p.inscripcion().getSocio().getEmail(), p.inscripcion().getNivel(), p.inscripcion().getElo()
    }, "Puesto", "Jugador", "Nivel", "Puntaje ELO");

    PanelAcademias(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        disciplina = new Selector<>(disciplinas(), Deporte::getNombre);
        disciplina.getAccessibleContext().setAccessibleName("Disciplina del ranking");
        disciplina.addActionListener(e -> cargarRanking());
        academias.accion("Inscribirme en una academia", this::inscribir);
        ranking.control(new javax.swing.JLabel("Ranking de la disciplina"));
        ranking.control(disciplina);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, academias, ranking);
        panel.setResizeWeight(0.4);
        add(panel);
        refrescar();
    }

    private List<DeporteIndividual> disciplinas() {
        return sesion.consultarDeportesIndividualesDisponibles().stream()
                .sorted(Comparator.comparing(Deporte::getNombre)).toList();
    }

    private void refrescar() {
        academias.cargar(InscripcionAcademia.getInscripciones().stream()
                .filter(i -> i.getSocio() == sesion.getUsuarioActual()).toList());
        cargarRanking();
    }

    private void cargarRanking() {
        DeporteIndividual elegida = disciplina.valor();
        if (elegida == null) {
            ranking.cargar(List.of());
            return;
        }
        List<Socio> socios = elegida.getRanking(RepositorioUsuarios.getRepositorioUsuarios().size());
        List<Puesto> puestos = new java.util.ArrayList<>();
        for (int i = 0; i < socios.size(); i++) puestos.add(new Puesto(i + 1, InscripcionAcademia.buscar(socios.get(i), elegida)));
        ranking.cargar(puestos);
    }

    private void inscribir() {
        Selector<DeporteIndividual> deporte = new Selector<>(disciplinas(), Deporte::getNombre);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Disciplina", deporte);
        if (formulario.confirmar(this, "Inscribirme en una academia", () -> sesion.inscribirEnDeporteIndividual(
                deporte.requerido("Selecciona una disciplina.")))) {
            disciplina.setSelectedItem(deporte.valor());
            refrescar();
        }
    }
}
