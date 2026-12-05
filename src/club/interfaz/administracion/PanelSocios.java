package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class PanelSocios extends JPanel {

    private final SesionActual sesion;
    private final Selector<String> estado = new Selector<>(List.of("Todos", "Activos", "Dados de baja"), texto -> texto);
    private final TablaDeportiva<Socio> socios = new TablaDeportiva<>(s -> new Object[] {
            s.getEmail(), s.getFechaNacimiento() == null ? "Sin registrar" : s.getFechaNacimiento(),
            s.isActivo() ? "Activo" : "Dado de baja"
    }, "Correo", "Fecha de nacimiento", "Estado");
    private final JButton corregir;
    private final JButton darDeBaja;

    PanelSocios(SesionActual sesion) {
        super(new BorderLayout());
        this.sesion = sesion;
        socios.control(new JLabel("Estado"));
        socios.control(estado);
        socios.accion("Registrar socio", this::registrar);
        corregir = socios.accion("Corregir fecha de nacimiento", this::corregir);
        darDeBaja = socios.accion("Dar de baja socio", this::darDeBaja);
        socios.alSeleccionar(this::actualizarAcciones);
        estado.addActionListener(e -> refrescar());
        add(socios);
        refrescar();
    }

    void refrescar() {
        socios.cargar(RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(Socio.class::isInstance).map(Socio.class::cast)
                .filter(s -> "Todos".equals(estado.valor()) || s.isActivo() == "Activos".equals(estado.valor()))
                .sorted(Comparator.comparing(Usuario::getEmail)).toList());
        actualizarAcciones();
    }

    private void actualizarAcciones() {
        Socio socio = socios.seleccion();
        boolean activo = socio != null && socio.isActivo();
        corregir.setEnabled(activo);
        darDeBaja.setEnabled(activo);
    }

    private void registrar() {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField correo = new JTextField(28);
        JPasswordField contrasenia = new JPasswordField(22);
        formulario.agregar("Correo", correo);
        formulario.agregar("Contraseña inicial (mín. 6 caracteres)", contrasenia);
        try {
            if (formulario.confirmar(this, "Registrar socio", () -> {
                char[] clave = contrasenia.getPassword();
                try {
                    sesion.registrarSocio(correo.getText().strip(), new String(clave));
                } finally {
                    Arrays.fill(clave, '\0');
                }
            })) refrescar();
        } finally {
            contrasenia.setText("");
        }
    }

    private void corregir() {
        Socio socio = socios.seleccion();
        JTextField nacimiento = new JTextField(12);
        if (socio.getFechaNacimiento() != null) nacimiento.setText(socio.getFechaNacimiento().toString());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Socio", new JLabel(socio.getEmail()));
        formulario.agregar("Nueva fecha (AAAA-MM-DD)", nacimiento);
        if (formulario.confirmar(this, "Corregir fecha de nacimiento",
                () -> sesion.editarFechaNacimiento(socio, FormularioDeportivo.fecha(nacimiento)))) refrescar();
    }

    private void darDeBaja() {
        Socio socio = socios.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Dar de baja la cuenta de " + socio.getEmail() + "?",
                "Dar de baja socio", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            sesion.darDeBaja(socio);
            refrescar();
        }
    }
}
