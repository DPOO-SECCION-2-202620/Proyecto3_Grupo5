package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.tienda.EstadoSugerencia;
import club.tienda.GestorTienda;
import club.tienda.SugerenciaProducto;
import club.tienda.TipoSugerencia;
import club.usuarios.Administrador;

final class PanelSugerencias extends JPanel implements ActionListener
{

    private static final String ENVIAR = "enviar";

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final boolean administrador;
    private final Selector<String> estado = new Selector<String>(
            List.of("Todas", "Pendiente", "Aprobada", "Rechazada"));
    private final TablaDeportiva<SugerenciaProducto> sugerencias;
    private final JTextArea detalle = new JTextArea(4, 30);
    private final JButton aprobar = new JButton("Aprobar sugerencia");
    private final JButton rechazar = new JButton("Rechazar sugerencia");

    PanelSugerencias(SesionActual sesion, GestorTienda gestor)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        administrador = sesion.getUsuarioActual() instanceof Administrador;
        if (administrador)
        {
            sugerencias = new TablaDeportiva<SugerenciaProducto>("Producto propuesto", "Empleado", "Tipo",
                    "Estado")
            {
                @Override
                protected Object[] crearFila(SugerenciaProducto elemento)
                {
                    return new Object[] { elemento.getNombre(), elemento.getSolicitante().getEmail(),
                            nombreTipo(elemento.getTipo()), estado(elemento.getEstado()) };
                }
            };
            sugerencias.control(new JLabel("Estado"));
            sugerencias.control(estado);
            sugerencias.control(aprobar);
            sugerencias.control(rechazar);
            estado.addActionListener(this);
            aprobar.addActionListener(this);
            rechazar.addActionListener(this);
        } else
        {
            sugerencias = new TablaDeportiva<SugerenciaProducto>("Producto propuesto", "Tipo", "Estado")
            {
                @Override
                protected Object[] crearFila(SugerenciaProducto elemento)
                {
                    return new Object[] { elemento.getNombre(), nombreTipo(elemento.getTipo()),
                            estado(elemento.getEstado()) };
                }
            };
            sugerencias.accion("Enviar sugerencia", ENVIAR, this);
        }

        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        JPanel descripcion = new JPanel(new BorderLayout(0, 4));
        descripcion.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 12, 12, 12));
        descripcion.add(new JLabel("Descripción de la sugerencia"), BorderLayout.NORTH);
        descripcion.add(new JScrollPane(detalle));
        JSplitPane vistas = new JSplitPane(JSplitPane.VERTICAL_SPLIT, sugerencias, descripcion);
        vistas.setResizeWeight(0.74);
        sugerencias.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelSugerencias.this.actualizarDetalle();
            }
        });
        add(vistas);
        refrescar();
    }

    private void refrescar()
    {
        List<SugerenciaProducto> registradas = administrador ? gestor.getSugerencias()
                : sesion.consultarMisSugerencias(gestor);
        sugerencias.cargar(filtrarSugerencias(registradas));
        actualizarDetalle();
    }

    private void actualizarDetalle()
    {
        SugerenciaProducto seleccion = sugerencias.seleccion();
        detalle.setText(seleccion == null ? "" : seleccion.getDescripcion());
        detalle.setCaretPosition(0);
        boolean pendiente = seleccion != null && seleccion.getEstado() == EstadoSugerencia.PENDIENTE;
        aprobar.setEnabled(pendiente);
        rechazar.setEnabled(pendiente);
    }

    private void enviar()
    {
        Selector<TipoSugerencia> tipo = new Selector<TipoSugerencia>(Arrays.asList(TipoSugerencia.values()))
        {
            @Override
            protected String describir(TipoSugerencia elemento)
            {
                return PanelSugerencias.nombreTipo(elemento);
            }
        };
        JTextField nombre = new JTextField(26);
        JTextArea descripcion = new JTextArea(4, 26);
        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Nombre del producto", nombre);
        formulario.agregar("Tipo", tipo);
        formulario.agregar("Descripción", new JScrollPane(descripcion));
        while (formulario.aceptar(this, "Enviar sugerencia"))
        {
            try
            {
                String texto = descripcion.getText().strip();
                if (texto.isEmpty())
                    throw new IllegalArgumentException("Escribe una descripción del producto.");
                sesion.registrarSugerencia(gestor, nombre.getText().strip(), texto, tipo.valor());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void resolver(boolean aceptar)
    {
        SugerenciaProducto sugerencia = sugerencias.seleccion();
        String accion = aceptar ? "Aprobar" : "Rechazar";
        if (JOptionPane.showConfirmDialog(this, "¿" + accion + " la sugerencia de " + sugerencia.getNombre() + "?",
                accion + " sugerencia", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        try
        {
            if (aceptar)
                sesion.aprobarSugerencia(gestor, sugerencia);
            else
                sesion.rechazarSugerencia(gestor, sugerencia);
            refrescar();
        } catch (IllegalArgumentException | IllegalStateException error)
        {
            JOptionPane.showMessageDialog(this, error.getMessage(), accion + " sugerencia",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String nombreTipo(TipoSugerencia tipo)
    {
        if (tipo == TipoSugerencia.ARTICULO)
            return "Artículo";
        if (tipo == TipoSugerencia.SNACK)
            return "Snack";
        return "Bebida";
    }

    private static String estado(EstadoSugerencia estado)
    {
        if (estado == EstadoSugerencia.PENDIENTE)
            return "Pendiente";
        if (estado == EstadoSugerencia.APROBADA)
            return "Aprobada";
        return "Rechazada";
    }

    private List<SugerenciaProducto> filtrarSugerencias(List<SugerenciaProducto> registradas)
    {
        List<SugerenciaProducto> resultado = new ArrayList<>();
        for (SugerenciaProducto sugerenciaProducto : registradas)
        {
            if ("Todas".equals(estado.valor()) || estado(sugerenciaProducto.getEstado()).equals(estado.valor()))
            {
                resultado.add(sugerenciaProducto);
            }
        }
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
        if (evento.getSource() == aprobar)
        {
            resolver(true);
            return;
        }
        if (evento.getSource() == rechazar)
        {
            resolver(false);
            return;
        }
        String comando = evento.getActionCommand();
        if (ENVIAR.equals(comando))
        {
            enviar();
        }
    }
}
