package club.interfaz;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import club.acceso.Autenticador;
import club.acceso.SesionActual;

final class PanelInicioSesion extends JPanel implements ActionListener
{
    private final Autenticador autenticador;
    private final VentanaPrincipal ventana;

    private final JTextField correo = new JTextField(26);
    private final JPasswordField contrasenia = new JPasswordField(26);
    private final JLabel mensaje = new JLabel(" ");
    private final JButton entrar = new JButton("Entrar");

    PanelInicioSesion(Autenticador autenticador, VentanaPrincipal ventana)
    {
        super(new GridBagLayout());

        JLabel titulo = new JLabel("Iniciar sesión");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));

        JLabel etiquetaCorreo = new JLabel("Correo");
        etiquetaCorreo.setLabelFor(correo);
        JLabel etiquetaContrasenia = new JLabel("Contraseña");
        etiquetaContrasenia.setLabelFor(contrasenia);
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.add(etiquetaCorreo);
        campos.add(correo);
        campos.add(etiquetaContrasenia);
        campos.add(contrasenia);

        mensaje.setForeground(new Color(0x9C2929));
        JPanel acciones = new JPanel(new BorderLayout(0, 8));
        acciones.add(mensaje, BorderLayout.NORTH);
        acciones.add(entrar, BorderLayout.EAST);

        JPanel formulario = new JPanel(new BorderLayout(0, 16));
        formulario.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        formulario.add(titulo, BorderLayout.NORTH);
        formulario.add(campos, BorderLayout.CENTER);
        formulario.add(acciones, BorderLayout.SOUTH);
        add(formulario);

        this.autenticador = autenticador;
        this.ventana = ventana;
        entrar.addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        autenticar();
    }

    private void autenticar()
    {
        String email = correo.getText().strip();
        char[] clave = contrasenia.getPassword();
        SesionActual sesion;
        try
        {
            if (email.isEmpty() || clave.length == 0)
            {
                mensaje.setText("Ingresa tu correo y contraseña.");
                if (email.isEmpty())
                    correo.requestFocusInWindow();
                else
                    contrasenia.requestFocusInWindow();
                return;
            }
            sesion = autenticador.autenticar(email, new String(clave));
        } catch (IllegalArgumentException | IllegalStateException error)
        {
            mensaje.setText("Credenciales inválidas o cuenta inactiva.");
            contrasenia.requestFocusInWindow();
            return;
        } finally
        {
            Arrays.fill(clave, '\0');
            contrasenia.setText("");
        }
        ventana.mostrarSesion(sesion);
    }

    JButton getBotonEntrar()
    {
        return entrar;
    }

    void preparar()
    {
        correo.setText("");
        contrasenia.setText("");
        mensaje.setText(" ");
        SwingUtilities.invokeLater(new Runnable()
        {
            @Override
            public void run()
            {
                correo.requestFocusInWindow();
            }
        });
    }
}
