package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionEquipo;
import club.acceso.SesionActual;
import club.deportes.Categoria;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;

final class PanelEquiposAdmin extends JPanel {

    private final SesionActual sesion;
    private final Selector<String> estado = new Selector<>(List.of("Todos", "Activos", "Dados de baja"), texto -> texto);
    private final TablaDeportiva<Equipo> equipos = new TablaDeportiva<>(e -> new Object[] {
            e.getNombre(), e.getDeporte().getNombre(), e.getCategoria(), e.getNomina().size(), e.getCupoMaximo(),
            e.getJugadoresHabilitados().size(), e.isActivo() ? "Activo" : "Dado de baja"
    }, "Equipo", "Deporte", "Categoría", "Jugadores", "Cupo máximo", "Habilitados", "Estado");
    private final TablaDeportiva<InscripcionEquipo> nomina = new TablaDeportiva<>(i -> new Object[] {
            i.getSocio().getEmail(), i.getPosicion(), i.getNumeroCamiseta()
    }, "Jugador", "Posición", "Camiseta");
    private final JButton darDeBaja;

    PanelEquiposAdmin(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        equipos.control(new JLabel("Estado"));
        equipos.control(estado);
        equipos.accion("Crear equipo", this::crear);
        darDeBaja = equipos.accion("Dar de baja equipo", this::darDeBaja);
        nomina.control(new JLabel("Nómina del equipo seleccionado"));
        equipos.alSeleccionar(this::actualizarDetalle);
        estado.addActionListener(e -> refrescar());
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, equipos, nomina);
        panel.setResizeWeight(0.56);
        add(panel);
        refrescar();
    }

    void refrescar() {
        equipos.cargar(Equipo.getEquiposRegistrados().values().stream()
                .filter(e -> "Todos".equals(estado.valor()) || e.isActivo() == "Activos".equals(estado.valor()))
                .sorted(Comparator.comparing(Equipo::getNombre)).toList());
        actualizarDetalle();
    }

    private void actualizarDetalle() {
        Equipo equipo = equipos.seleccion();
        nomina.cargar(equipo == null ? List.of() : equipo.getNomina());
        darDeBaja.setEnabled(equipo != null && equipo.isActivo());
    }

    private void crear() {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField nombre = new JTextField(22);
        Selector<DeporteConjunto> deporte = new Selector<>(Deporte.getDeportesRegistrados().values().stream()
                .filter(DeporteConjunto.class::isInstance).map(DeporteConjunto.class::cast)
                .sorted(Comparator.comparing(Deporte::getNombre)).toList(), Deporte::getNombre);
        Selector<Categoria> categoria = new Selector<>(Arrays.asList(Categoria.values()), Enum::name);
        JSpinner cupo = FormularioDeportivo.entero(15, 1, 40);
        JLabel rango = new JLabel();
        Runnable mostrarRango = () -> rango.setText(deporte.valor() == null ? "Selecciona el deporte"
                : "Cupo permitido · " + deporte.valor().getMinimoJugadores() + " a 40");
        deporte.addActionListener(e -> mostrarRango.run());
        mostrarRango.run();
        formulario.agregar("Nombre", nombre);
        formulario.agregar("Deporte", deporte);
        formulario.agregar("Categoría", categoria);
        formulario.agregar("Cupo máximo", cupo);
        formulario.agregar("", rango);
        if (formulario.confirmar(this, "Crear equipo", () -> sesion.crearEquipo(nombre.getText().strip(),
                categoria.valor(), FormularioDeportivo.valorEntero(cupo), deporte.requerido("Selecciona un deporte.")))) refrescar();
    }

    private void darDeBaja() {
        Equipo equipo = equipos.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Dar de baja a " + equipo.getNombre() + "?",
                "Dar de baja equipo", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            sesion.darDeBaja(equipo);
            refrescar();
        }
    }
}
