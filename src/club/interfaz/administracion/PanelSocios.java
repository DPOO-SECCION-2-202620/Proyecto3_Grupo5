package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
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

final class PanelSocios extends JPanel implements ActionListener
{

    private static final String REGISTRAR = "registrar";
    private static final String CORREGIR = "corregir";
    private static final String DAR_DE_BAJA = "darDeBaja";

    private final SesionActual sesion;
    private final Selector<String> estado = new Selector<String>(List.of("Todos", "Activos", "Dados de baja"));
    private final TablaDeportiva<Socio> socios = new TablaDeportiva<Socio>("Correo", "Fecha de nacimiento",
            "Estado")
    {
        @Override
        protected Object[] crearFila(Socio socio)
        {
            return new Object[] { socio.getEmail(),
                    socio.getFechaNacimiento() == null ? "Sin registrar" : socio.getFechaNacimiento(),
                    socio.isActivo() ? "Activo" : "Dado de baja" };
        }
    };
    private final JButton corregir;
    private final JButton darDeBaja;

    PanelSocios(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        socios.control(new JLabel("Estado"));
        socios.control(estado);
        socios.accion("Registrar socio", REGISTRAR, this);
        corregir = socios.accion("Corregir fecha de nacimiento", CORREGIR, this);
        darDeBaja = socios.accion("Dar de baja socio", DAR_DE_BAJA, this);
        socios.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelSocios.this.actualizarAcciones();
            }
        });
        estado.addActionListener(this);
        add(socios);
        refrescar();
    }

    void refrescar()
    {
        socios.cargar(sociosPorEstado());
        actualizarAcciones();
    }

    private void actualizarAcciones()
    {
        Socio socio = socios.seleccion();
        boolean activo = socio != null && socio.isActivo();
        corregir.setEnabled(activo);
        darDeBaja.setEnabled(activo);
    }

    private void registrar()
    {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField correo = new JTextField(28);
        JPasswordField contrasenia = new JPasswordField(22);
        formulario.agregar("Correo", correo);
        formulario.agregar("Contraseña inicial (mín. 6 caracteres)", contrasenia);
        try
        {
            while (formulario.aceptar(this, "Registrar socio"))
            {
                try
                {
                    char[] clave = contrasenia.getPassword();
                    try
                    {
                        sesion.registrarSocio(correo.getText().strip(), new String(clave));
                    } finally
                    {
                        Arrays.fill(clave, '\0');
                    }
                } catch (IllegalArgumentException | IllegalStateException error)
                {
                    formulario.mostrarError(this, error);
                    continue;
                }
                refrescar();
                break;
            }
        } finally
        {
            contrasenia.setText("");
        }
    }

    private void corregir()
    {
        Socio socio = socios.seleccion();
        JTextField nacimiento = new JTextField(12);
        if (socio.getFechaNacimiento() != null)
            nacimiento.setText(socio.getFechaNacimiento().toString());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Socio", new JLabel(socio.getEmail()));
        formulario.agregar("Nueva fecha (AAAA-MM-DD)", nacimiento);
        while (formulario.aceptar(this, "Corregir fecha de nacimiento"))
        {
            try
            {
                sesion.editarFechaNacimiento(socio, FormularioDeportivo.fecha(nacimiento));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void darDeBaja()
    {
        Socio socio = socios.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Dar de baja la cuenta de " + socio.getEmail() + "?",
                "Dar de baja socio", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
        {
            sesion.darDeBaja(socio);
            refrescar();
        }
    }

    private List<Socio> sociosPorEstado()
    {
        List<Socio> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!(usuario instanceof Socio))
                continue;
            Socio valor = (Socio) usuario;
            if ("Todos".equals(estado.valor()) || valor.isActivo() == "Activos".equals(estado.valor()))
            {
                resultado.add(valor);
            }
        }
        resultado.sort(new Comparator<Socio>()
        {
            @Override
            public int compare(Socio primero, Socio segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == estado)
        {
            refrescar();
            return;
        }
        String comando = evento.getActionCommand();
        if (REGISTRAR.equals(comando))
        {
            registrar();
        } else if (CORREGIR.equals(comando))
        {
            corregir();
        } else if (DAR_DE_BAJA.equals(comando))
        {
            darDeBaja();
        }
    }
}
