package club.interfaz.torneos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.Empleado;
import club.personal.Entrenador;
import club.torneos.CatalogoTorneos;
import club.torneos.EstadoTorneo;
import club.torneos.InscripcionTorneo;
import club.torneos.ModalidadTorneo;
import club.torneos.TorneoInterno;
import club.usuarios.Administrador;
import club.usuarios.Usuario;

public final class PanelTorneos extends JPanel {

    private final SesionActual sesion;
    private final Usuario usuario;
    private final DialogosTorneo dialogos;
    private final TablaDeportiva<TorneoInterno> torneos = new TablaDeportiva<>(t -> new Object[] {
            t.getId(), t.getDeporte().getNombre(), t.getCategoria(), t.getModalidad(), t.getTipo(),
            PresentacionDeportiva.fecha(t.getFechaInicio()), PresentacionTorneo.estado(t.getEstado()), t.getCuposDisponibles()
    }, "Torneo", "Disciplina", "Categoría o nivel", "Modalidad", "Tipo", "Inicio", "Estado", "Cupos libres");
    private final PanelDetalleTorneo detalle = new PanelDetalleTorneo();
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING));
    private final Selector<String> estado = new Selector<>(filtro(Arrays.stream(EstadoTorneo.values())
            .map(PresentacionTorneo::estado).toList()), texto -> texto);
    private final Selector<String> modalidad = new Selector<>(filtro(Arrays.stream(ModalidadTorneo.values())
            .map(Enum::name).toList()), texto -> texto);
    private final Selector<String> disciplina = new Selector<>(filtro(Deporte.getDeportesRegistrados().values().stream()
            .map(Deporte::getNombre).sorted().toList()), texto -> texto);

    private final JButton iniciar = new JButton("Iniciar torneo");
    private final JButton externa = new JButton("Inscribir externo");
    private final JButton encuentro = new JButton("Registrar encuentro");
    private final JButton resultado = new JButton("Registrar resultado");
    private final JButton finalizar = new JButton("Finalizar torneo");
    private final JButton inscribirme = new JButton("Inscribirme");
    private final JButton retirarme = new JButton("Retirarme");
    private final JButton inscribirEquipo = new JButton("Inscribir equipo");

    public PanelTorneos(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        usuario = sesion.getUsuarioActual();
        dialogos = new DialogosTorneo(this, sesion);
        torneos.control(new JLabel("Disciplina"));
        torneos.control(disciplina);
        torneos.control(new JLabel("Modalidad"));
        torneos.control(modalidad);
        torneos.control(new JLabel("Estado"));
        torneos.control(estado);
        disciplina.addActionListener(e -> refrescar());
        modalidad.addActionListener(e -> refrescar());
        estado.addActionListener(e -> refrescar());
        torneos.alSeleccionar(this::mostrarDetalle);

        if (usuario instanceof Administrador) prepararAdministrador();
        else prepararParticipante();
        JPanel informacion = new JPanel(new BorderLayout());
        informacion.add(acciones, BorderLayout.NORTH);
        informacion.add(detalle, BorderLayout.CENTER);
        JSplitPane secciones = new JSplitPane(JSplitPane.VERTICAL_SPLIT, torneos, informacion);
        secciones.setResizeWeight(0.42);
        add(secciones);
        refrescar();
    }

    private void prepararAdministrador() {
        torneos.accion("Crear torneo", () -> ejecutarFormulario(dialogos::crear));
        acciones.add(iniciar);
        acciones.add(externa);
        acciones.add(encuentro);
        acciones.add(resultado);
        acciones.add(finalizar);
        iniciar.addActionListener(e -> confirmar("Iniciar torneo", "Al iniciar se cierran las inscripciones y los retiros. ¿Continuar?",
                () -> sesion.iniciarTorneo(torneos.seleccion())));
        externa.addActionListener(e -> ejecutarFormulario(() -> dialogos.inscribirExterno(torneos.seleccion())));
        encuentro.addActionListener(e -> ejecutarFormulario(() -> dialogos.registrarEncuentro(torneos.seleccion())));
        resultado.addActionListener(e -> ejecutarFormulario(() -> dialogos.registrarResultado(torneos.seleccion())));
        finalizar.addActionListener(e -> confirmar("Finalizar torneo", "¿Finalizar el torneo seleccionado?",
                () -> sesion.finalizarTorneo(torneos.seleccion())));
    }

    private void prepararParticipante() {
        acciones.add(inscribirme);
        acciones.add(retirarme);
        inscribirme.addActionListener(e -> ejecutarFormulario(() -> dialogos.inscribirse(torneos.seleccion())));
        retirarme.addActionListener(e -> {
            TorneoInterno torneo = torneos.seleccion();
            String mensaje = torneo.getModalidad() == ModalidadTorneo.DOBLES
                    ? "¿Retirar a ambos integrantes de la pareja y liberar el cupo?" : "¿Retirar tu inscripción y liberar el cupo?";
            confirmar("Retirarme del torneo", mensaje, () -> sesion.retirarseDeTorneo(torneo));
        });
        if (usuario instanceof Entrenador) {
            acciones.add(inscribirEquipo);
            inscribirEquipo.addActionListener(e -> ejecutarFormulario(() -> dialogos.inscribirEquipo(torneos.seleccion())));
        }
        if (usuario instanceof Empleado) {
            acciones.add(new JLabel("Torneos competitivos del personal · Inscripción sin costo y sin premio en efectivo"));
        }
    }

    private void refrescar() {
        torneos.cargar(CatalogoTorneos.getTorneos().stream()
                .filter(t -> coincide(disciplina.valor(), t.getDeporte().getNombre())
                        && coincide(modalidad.valor(), t.getModalidad().name())
                        && coincide(estado.valor(), PresentacionTorneo.estado(t.getEstado())))
                .sorted(Comparator.comparingInt(TorneoInterno::getId).reversed()).toList());
        mostrarDetalle();
    }

    private void mostrarDetalle() {
        TorneoInterno torneo = torneos.seleccion();
        detalle.mostrar(torneo, usuario);
        boolean pendiente = torneo != null && torneo.getEstado() == EstadoTorneo.PENDIENTE;
        boolean enCurso = torneo != null && torneo.getEstado() == EstadoTorneo.EN_CURSO;
        boolean propio = torneo != null && torneo.getAdministradorResponsable() == usuario;
        boolean equipos = torneo != null && torneo.getModalidad() == ModalidadTorneo.EQUIPOS;
        boolean hayCupos = pendiente && torneo.getCuposDisponibles() > 0;
        boolean inscrito = torneo != null && torneo.estaInscrito(usuario);

        iniciar.setEnabled(propio && pendiente);
        externa.setEnabled(propio && hayCupos && !equipos);
        encuentro.setEnabled(propio && enCurso && torneo.getInscripciones().stream().filter(InscripcionTorneo::isActiva).count() >= 2);
        resultado.setEnabled(propio && enCurso && torneo.getEncuentros().stream().anyMatch(e -> !e.tieneResultado()));
        finalizar.setEnabled(propio && enCurso);
        inscribirme.setEnabled(hayCupos && !equipos && !inscrito);
        retirarme.setEnabled(pendiente && inscrito);
        inscribirEquipo.setEnabled(hayCupos && equipos);
    }

    private void ejecutarFormulario(BooleanSupplier operacion) {
        if (operacion.getAsBoolean()) refrescar();
    }

    private void confirmar(String titulo, String mensaje, Runnable operacion) {
        if (JOptionPane.showConfirmDialog(this, mensaje, titulo, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            operacion.run();
            refrescar();
        } catch (IllegalArgumentException | IllegalStateException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), titulo, JOptionPane.ERROR_MESSAGE);
        }
    }

    private static List<String> filtro(List<String> opciones) {
        List<String> filtro = new ArrayList<>(List.of("Todas"));
        filtro.addAll(opciones);
        return filtro;
    }

    private static boolean coincide(String filtro, String valor) {
        return "Todas".equals(filtro) || valor.equals(filtro);
    }
}
