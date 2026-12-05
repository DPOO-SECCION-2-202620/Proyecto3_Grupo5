package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.Empleado;
import club.tienda.Articulo;
import club.tienda.Bebida;
import club.tienda.CodigoDescuento;
import club.tienda.GestorTienda;
import club.tienda.Producto;
import club.tienda.Snack;
import club.usuarios.RepositorioUsuarios;
import club.usuarios.Usuario;

final class PanelCatalogoAdmin extends JPanel implements ActionListener
{

    private static final String REGISTRAR_PRODUCTO = "registrarProducto";
    private static final String ASIGNAR_CODIGO = "asignarCodigo";

    private enum TipoProducto {
        ARTICULO, BEBIDA, SNACK
    }

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final TablaDeportiva<Producto> catalogo = new TablaDeportiva<Producto>("Producto", "Tipo o categoría",
            "Precio unitario", "Descripción")
    {
        @Override
        protected Object[] crearFila(Producto elemento)
        {
            return new Object[] { elemento.getNombre(),
                    elemento instanceof Articulo ? ((Articulo) elemento).getCategoria()
                            : PresentacionComercial.tipo(elemento),
                    PresentacionComercial.dinero(elemento.getPrecio()), elemento.getDescripcion() };
        }
    };
    private final TablaDeportiva<CodigoDescuento> codigos = new TablaDeportiva<CodigoDescuento>("Código de tienda",
            "Empleado", "Descuento propio")
    {
        @Override
        protected Object[] crearFila(CodigoDescuento elemento)
        {
            return new Object[] { elemento.getCodigo(), elemento.getPropietario().getEmail(),
                    Math.round(elemento.porcentajePara(elemento.getPropietario()) * 100) + " %" };
        }
    };

    PanelCatalogoAdmin(SesionActual sesion, GestorTienda gestor)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        catalogo.accion("Registrar producto", REGISTRAR_PRODUCTO, this);
        codigos.accion("Asignar código de empleado", ASIGNAR_CODIGO, this);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, catalogo, codigos);
        panel.setResizeWeight(0.6);
        add(panel);
        refrescar();
    }

    private void refrescar()
    {
        catalogo.cargar(productosPorNombre());
        codigos.cargar(codigosOrdenados());
    }

    private void registrarProducto()
    {
        Selector<TipoProducto> tipo = new Selector<TipoProducto>(List.of(TipoProducto.values()))
        {
            @Override
            protected String describir(TipoProducto t)
            {
                if (t == TipoProducto.ARTICULO)
                    return "Artículo deportivo";
                if (t == TipoProducto.BEBIDA)
                    return "Bebida";
                return "Snack";
            }
        };
        JTextField nombre = new JTextField(26);
        JTextField descripcion = new JTextField(30);
        JSpinner precio = new JSpinner(new SpinnerNumberModel(0.0, 0.0, Double.MAX_VALUE, 100.0));
        precio.setEditor(new JSpinner.NumberEditor(precio, "0.##"));
        JTextField categoria = new JTextField(20);
        JTextField alergenos = new JTextField(25);
        JCheckBox caliente = new JCheckBox("Bebida caliente");
        CardLayout tipoDetalle = new CardLayout();
        JPanel detalle = new JPanel(tipoDetalle);
        detalle.add(campo("Categoría", categoria), TipoProducto.ARTICULO.name());
        detalle.add(caliente, TipoProducto.BEBIDA.name());
        detalle.add(campo("Alérgenos separados por coma", alergenos), TipoProducto.SNACK.name());
        tipo.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                tipoDetalle.show(detalle, tipo.valor().name());
            }
        });

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Tipo", tipo);
        formulario.agregar("Nombre", nombre);
        formulario.agregar("Descripción", descripcion);
        formulario.agregar("Precio (COP)", precio);
        formulario.agregar("", detalle);
        while (formulario.aceptar(this, "Registrar producto"))
        {
            try
            {
                String nombreProducto = nombre.getText().strip();
                String descripcionProducto = descripcion.getText().strip();
                double valor = leerPrecio(precio);
                Producto producto;
                if (tipo.valor() == TipoProducto.ARTICULO)
                {
                    String clase = categoria.getText().strip();
                    if (clase.isEmpty())
                        throw new IllegalArgumentException("Ingresa la categoría del artículo.");
                    producto = new Articulo(nombreProducto, descripcionProducto, valor, clase);
                } else if (tipo.valor() == TipoProducto.BEBIDA)
                {
                    producto = new Bebida(nombreProducto, descripcionProducto, valor, caliente.isSelected());
                } else
                {
                    producto = new Snack(nombreProducto, descripcionProducto, valor, leerAlergenos(alergenos));
                }
                sesion.registrarProducto(gestor, producto);
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void asignarCodigo()
    {
        Selector<Empleado> empleado = new Selector<Empleado>(empleadosActivos())
        {
            @Override
            protected String describir(Empleado elemento)
            {
                return elemento.getEmail();
            }
        };
        JTextField codigo = new JTextField(18);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Empleado", empleado);
        formulario.agregar("Código", codigo);
        while (formulario.aceptar(this, "Asignar código de empleado"))
        {
            try
            {
                sesion.registrarCodigoEmpleado(gestor, codigo.getText().strip(),
                        empleado.requerido("Selecciona un empleado activo."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private static JPanel campo(String etiqueta, JTextField valor)
    {
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar(etiqueta, valor);
        return formulario;
    }

    private static double leerPrecio(JSpinner campo)
    {
        try
        {
            campo.commitEdit();
            return ((Number) campo.getValue()).doubleValue();
        } catch (ParseException error)
        {
            throw new IllegalArgumentException("Ingresa un precio válido.");
        }
    }

    private List<CodigoDescuento> codigosOrdenados()
    {
        List<CodigoDescuento> resultado = new ArrayList<>();
        for (CodigoDescuento codigoDescuento : gestor.getCodigos())
        {
            resultado.add(codigoDescuento);
        }
        resultado.sort(new Comparator<CodigoDescuento>()
        {
            @Override
            public int compare(CodigoDescuento primero, CodigoDescuento segundo)
            {
                return primero.getCodigo().compareTo(segundo.getCodigo());
            }
        });
        return resultado;
    }

    private List<Empleado> empleadosActivos()
    {
        List<Empleado> resultado = new ArrayList<>();
        for (Usuario usuario : RepositorioUsuarios.getRepositorioUsuarios().values())
        {
            if (!usuario.isActivo())
                continue;
            if (usuario instanceof Empleado)
            {
                resultado.add((Empleado) usuario);
            }
        }
        resultado.sort(new Comparator<Empleado>()
        {
            @Override
            public int compare(Empleado primero, Empleado segundo)
            {
                return primero.getEmail().compareTo(segundo.getEmail());
            }
        });
        return resultado;
    }

    private List<Producto> productosPorNombre()
    {
        List<Producto> resultado = new ArrayList<>();
        for (Producto producto : gestor.getProductos())
        {
            resultado.add(producto);
        }
        resultado.sort(new Comparator<Producto>()
        {
            @Override
            public int compare(Producto primero, Producto segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private List<String> leerAlergenos(JTextField alergenos)
    {
        List<String> resultado = new ArrayList<>();
        for (String texto : alergenos.getText().split(","))
        {
            String valor = texto.strip();
            if (valor.isEmpty())
                continue;
            if (!resultado.contains(valor))
                resultado.add(valor);
        }
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        String comando = evento.getActionCommand();
        if (REGISTRAR_PRODUCTO.equals(comando))
        {
            registrarProducto();
        } else if (ASIGNAR_CODIGO.equals(comando))
        {
            asignarCodigo();
        }
    }
}
