package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionEquipo;
import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.usuarios.Socio;

final class PanelEquiposSocio extends JPanel {

    private final SesionActual sesion;
    private final Socio socio;
    private final TablaDeportiva<InscripcionEquipo> equipos = new TablaDeportiva<>(i -> new Object[] {
            i.getEquipo().getNombre(), i.getEquipo().getDeporte().getNombre(), i.getEquipo().getCategoria(),
            i.getNumeroCamiseta(), i.getPosicion()
    }, "Equipo", "Deporte", "Categoría", "Camiseta", "Posición");
    private final JLabel perfil = new JLabel();
    private final JButton registrarNacimiento;
    private final JButton cambiarCamiseta;
    private final JButton cambiarPosicion;

    PanelEquiposSocio(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        socio = (Socio) sesion.getUsuarioActual();
        equipos.accion("Inscribirme en un equipo", this::inscribir);
        cambiarCamiseta = equipos.accion("Cambiar camiseta", this::cambiarCamiseta);
        cambiarPosicion = equipos.accion("Cambiar posición", this::cambiarPosicion);
        registrarNacimiento = equipos.accion("Registrar nacimiento", this::registrarNacimiento);
        equipos.control(perfil);
        equipos.alSeleccionar(this::actualizarAcciones);
        add(equipos);
        refrescar();
    }

    private void refrescar() {
        perfil.setText("Nacimiento · " + (socio.getFechaNacimiento() == null ? "Pendiente" : socio.getFechaNacimiento())
                + "     Suspensión · " + socio.getSuspensionRestante());
        registrarNacimiento.setEnabled(socio.getFechaNacimiento() == null);
        equipos.cargar(socio.getInscripciones());
        actualizarAcciones();
    }

    private void actualizarAcciones() {
        boolean seleccionado = equipos.seleccion() != null;
        cambiarCamiseta.setEnabled(seleccionado);
        cambiarPosicion.setEnabled(seleccionado);
    }

    private boolean registrarNacimiento() {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField nacimiento = new JTextField(12);
        formulario.agregar("Fecha de nacimiento (AAAA-MM-DD)", nacimiento);
        boolean registrado = formulario.confirmar(this, "Registrar fecha de nacimiento",
                () -> sesion.registrarFechaNacimiento(FormularioDeportivo.fecha(nacimiento)));
        if (registrado) refrescar();
        return registrado;
    }

    private void inscribir() {
        if (socio.getFechaNacimiento() == null && !registrarNacimiento()) return;
        List<DeporteConjunto> disponibles = Deporte.getDeportesRegistrados().values().stream()
                .filter(DeporteConjunto.class::isInstance).map(DeporteConjunto.class::cast)
                .sorted(Comparator.comparing(Deporte::getNombre)).toList();
        Selector<DeporteConjunto> deporte = new Selector<>(disponibles, Deporte::getNombre);
        Selector<Equipo> equipo = new Selector<>(List.of(), e -> e.getNombre() + " · " + e.getCategoria()
                + " · " + e.getCuposDisponibles() + " cupos");
        Selector<Enum<?>> posicion = new Selector<>(List.of(), Enum::name);
        JSpinner camiseta = FormularioDeportivo.entero(1, 0, Integer.MAX_VALUE);
        Runnable actualizar = () -> {
            DeporteConjunto elegido = deporte.valor();
            equipo.cargar(elegido == null ? List.of() : sesion.consultarEquiposDisponibles(elegido).stream()
                    .sorted(Comparator.comparing(Equipo::getNombre)).toList());
            posicion.cargar(elegido == null ? List.of() : elegido.getPosiciones());
        };
        deporte.addActionListener(e -> actualizar.run());
        actualizar.run();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Deporte", deporte);
        formulario.agregar("Equipo disponible", equipo);
        formulario.agregar("Posición", posicion);
        formulario.agregar("Camiseta", camiseta);
        if (formulario.confirmar(this, "Inscribirme en un equipo", () -> sesion.inscribirEnEquipo(
                equipo.requerido("No hay equipos disponibles para esta categoría y deporte."),
                posicion.requerido("Selecciona una posición."), FormularioDeportivo.valorEntero(camiseta)))) refrescar();
    }

    private void cambiarCamiseta() {
        InscripcionEquipo inscripcion = equipos.seleccion();
        JSpinner camiseta = FormularioDeportivo.entero(inscripcion.getNumeroCamiseta(), 0, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Nuevo dorsal", camiseta);
        if (formulario.confirmar(this, "Cambiar camiseta", () -> sesion.actualizarNumeroCamiseta(inscripcion,
                FormularioDeportivo.valorEntero(camiseta)))) refrescar();
    }

    private void cambiarPosicion() {
        InscripcionEquipo inscripcion = equipos.seleccion();
        DeporteConjunto deporte = (DeporteConjunto) inscripcion.getEquipo().getDeporte();
        Selector<Enum<?>> posicion = new Selector<>(deporte.getPosiciones(), Enum::name);
        posicion.setSelectedItem(inscripcion.getPosicion());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Nueva posición", posicion);
        if (formulario.confirmar(this, "Cambiar posición", () -> sesion.actualizarPosicion(inscripcion,
                posicion.requerido("Selecciona una posición.")))) refrescar();
    }
}
