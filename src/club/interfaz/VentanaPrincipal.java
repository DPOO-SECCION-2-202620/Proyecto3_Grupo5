package club.interfaz;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import club.ClubDeportivoSeneca;
import club.acceso.SesionActual;
import club.interfaz.administracion.PanelAdministracionDeportiva;
import club.interfaz.comercial.PanelCompras;
import club.interfaz.comercial.PanelGestionComercial;
import club.interfaz.deportes.PanelDeportesSocio;
import club.interfaz.entrenamiento.PanelDeportesEntrenador;
import club.interfaz.personal.PanelMisTurnos;
import club.interfaz.personal.PanelTurnosAdmin;
import club.interfaz.reportes.PanelReportesClub;
import club.interfaz.torneos.PanelTorneos;
import club.personal.Empleado;
import club.personal.Entrenador;
import club.personal.Fisioterapeuta;
import club.usuarios.Administrador;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class VentanaPrincipal extends JFrame implements ActionListener
{

    private static final String NOMBRE_CLUB = "Club Deportivo Séneca";
    private static final String INICIO = "inicio";
    private static final String SESION = "sesion";
    private static final String GUARDADO = "guardado";

    private final ClubDeportivoSeneca club;
    private final CardLayout navegacion = new CardLayout();
    private final JPanel contenido = new JPanel(navegacion);
    private final JPanel areaUsuario = new JPanel(new BorderLayout());
    private final JLabel cuenta = new JLabel(NOMBRE_CLUB);
    private final JButton cerrarSesion = new JButton("Cerrar sesión");
    private final JButton guardarYSalir = new JButton("Guardar y salir");
    private final PanelInicioSesion inicioSesion;

    private SesionActual sesion;
    private boolean guardando;

    VentanaPrincipal(ClubDeportivoSeneca club)
    {
        super(NOMBRE_CLUB);
        this.club = club;
        inicioSesion = new PanelInicioSesion(club.getAutenticador(), this);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        acciones.add(cerrarSesion);
        acciones.add(guardarYSalir);
        JPanel barra = new JPanel(new BorderLayout(12, 0));
        barra.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 12));
        barra.add(cuenta, BorderLayout.CENTER);
        barra.add(acciones, BorderLayout.EAST);

        contenido.add(inicioSesion, INICIO);
        contenido.add(areaUsuario, SESION);
        contenido.add(crearPanelGuardado(), GUARDADO);
        add(barra, BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);

        cerrarSesion.addActionListener(this);
        guardarYSalir.addActionListener(this);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent e)
            {
                guardarYSalir();
            }
        });

        mostrarInicio();
        setMinimumSize(new Dimension(1000, 680));
        setSize(1100, 740);
        setLocationRelativeTo(null);
    }

    private void mostrarInicio()
    {
        cuenta.setText(NOMBRE_CLUB);
        setTitle(NOMBRE_CLUB);
        cerrarSesion.setVisible(false);
        navegacion.show(contenido, INICIO);
        getRootPane().setDefaultButton(inicioSesion.getBotonEntrar());
        inicioSesion.preparar();
    }

    void mostrarSesion(SesionActual nuevaSesion)
    {
        sesion = nuevaSesion;
        Usuario usuario = sesion.getUsuarioActual();
        cuenta.setText(rol(usuario) + " · " + usuario.getEmail());
        cerrarSesion.setVisible(true);
        getRootPane().setDefaultButton(null);

        areaUsuario.add(menu(usuario), BorderLayout.CENTER);
        navegacion.show(contenido, SESION);
    }

    private JTabbedPane menu(Usuario usuario)
    {
        JTabbedPane menu = new JTabbedPane();
        if (usuario instanceof Administrador)
        {
            PanelReportesClub reportes = new PanelReportesClub(sesion);
            menu.addTab("Reportes del club", reportes);
            menu.addTab("Administración deportiva", new PanelAdministracionDeportiva(sesion));
            menu.addTab("Personal y turnos", new PanelTurnosAdmin(sesion));
            menu.addTab("Gestión comercial", new PanelGestionComercial(sesion, club.getGestorTienda()));
            menu.addChangeListener(new ChangeListener()
            {
                @Override
                public void stateChanged(ChangeEvent e)
                {
                    if (menu.getSelectedComponent() == reportes)
                        reportes.refrescar();
                }
            });
        } else
        {
            if (usuario instanceof Socio)
                menu.addTab("Deportes", new PanelDeportesSocio(sesion));
            if (usuario instanceof Entrenador)
                menu.addTab("Deportes", new PanelDeportesEntrenador(sesion));
            if (usuario instanceof Empleado)
                menu.addTab("Mis turnos", new PanelMisTurnos(sesion));
            if (usuario instanceof Socio || usuario instanceof Empleado)
                menu.addTab("Compras", new PanelCompras(sesion, club.getGestorTienda()));
        }
        menu.addTab("Torneos", new PanelTorneos(sesion));
        return menu;
    }

    private void cerrarSesion()
    {
        sesion.cerrarSesion();
        sesion = null;
        areaUsuario.removeAll();
        mostrarInicio();
    }

    private void guardarYSalir()
    {
        if (guardando)
            return;
        int opcion = JOptionPane.showConfirmDialog(this, "¿Guardar los datos y cerrar la aplicación?",
                "Guardar y salir", JOptionPane.OK_CANCEL_OPTION);
        if (opcion != JOptionPane.OK_OPTION)
            return;

        guardando = true;
        guardarYSalir.setEnabled(false);
        cerrarSesion.setEnabled(false);
        getRootPane().setDefaultButton(null);
        navegacion.show(contenido, GUARDADO);

        new SwingWorker<Void, Void>()
        {
            @Override
            protected Void doInBackground()
            {
                club.close();
                return null;
            }

            @Override
            protected void done()
            {
                try
                {
                    get();
                    if (sesion != null)
                        sesion.cerrarSesion();
                    dispose();
                } catch (ExecutionException error)
                {
                    mostrarErrorGuardado(error.getCause().getMessage());
                } catch (InterruptedException error)
                {
                    Thread.currentThread().interrupt();
                    mostrarErrorGuardado("El guardado fue interrumpido.");
                }
            }
        }.execute();
    }

    private void mostrarErrorGuardado(String detalle)
    {
        guardando = false;
        guardarYSalir.setEnabled(true);
        cerrarSesion.setEnabled(true);
        navegacion.show(contenido, sesion == null ? INICIO : SESION);
        if (sesion == null)
            getRootPane().setDefaultButton(inicioSesion.getBotonEntrar());
        JOptionPane.showMessageDialog(this, detalle, "No se pudieron guardar los datos",
                JOptionPane.ERROR_MESSAGE);
    }

    private static JPanel crearPanelGuardado()
    {
        JPanel panel = new JPanel(new GridBagLayout());
        JPanel estado = new JPanel(new BorderLayout(0, 12));
        JProgressBar progreso = new JProgressBar();
        progreso.setIndeterminate(true);
        estado.add(new JLabel("Guardando los datos del club…"), BorderLayout.NORTH);
        estado.add(progreso, BorderLayout.CENTER);
        panel.add(estado);
        return panel;
    }

    private static String rol(Usuario usuario)
    {
        if (usuario instanceof Administrador)
            return "Administrador";
        if (usuario instanceof Socio)
            return "Socio";
        if (usuario instanceof Entrenador)
            return "Entrenador";
        if (usuario instanceof Fisioterapeuta)
            return "Fisioterapeuta";
        return "Usuario";
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == cerrarSesion)
        {
            cerrarSesion();
            return;
        }
        if (evento.getSource() == guardarYSalir)
        {
            guardarYSalir();
            return;
        }
    }
}
