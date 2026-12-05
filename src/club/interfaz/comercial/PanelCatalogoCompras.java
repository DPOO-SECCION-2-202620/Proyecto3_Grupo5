package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.reportes.RubroVenta;
import club.tienda.Articulo;
import club.tienda.Bebida;
import club.tienda.DetalleVenta;
import club.tienda.GestorTienda;
import club.tienda.Producto;
import club.tienda.ProductoCafeteria;
import club.tienda.Snack;
import club.tienda.Venta;

final class PanelCatalogoCompras extends JPanel implements ActionListener
{

    private static final String AGREGAR = "agregar";
    private static final String CAMBIAR = "cambiar";
    private static final String QUITAR = "quitar";
    private static final String COMPRAR = "comprar";

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final RubroVenta rubro;
    private final Map<Producto, Integer> cantidades = new LinkedHashMap<>();
    private final Selector<String> tipo = new Selector<String>(List.of("Todos", "Bebidas", "Snacks"));
    private final TablaDeportiva<Producto> catalogo;
    private final TablaDeportiva<DetalleVenta> carrito = new TablaDeportiva<DetalleVenta>("Producto en el carrito",
            "Precio unitario", "Cantidad", "Subtotal")
    {
        @Override
        protected Object[] crearFila(DetalleVenta detalle)
        {
            return new Object[] { detalle.getProducto().getNombre(),
                    PresentacionComercial.dinero(detalle.getPrecioUnitario()), detalle.getCantidad(),
                    PresentacionComercial.dinero(detalle.getSubtotal()) };
        }
    };
    private final JLabel subtotal = new JLabel();
    private final JButton agregar;
    private final JButton cambiar;
    private final JButton quitar;
    private final JButton revisar;

    PanelCatalogoCompras(SesionActual sesion, GestorTienda gestor, RubroVenta rubro)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        this.rubro = rubro;
        if (rubro == RubroVenta.TIENDA)
        {
            catalogo = new TablaDeportiva<Producto>("Artículo", "Categoría", "Precio unitario", "Existencias")
            {
                @Override
                protected Object[] crearFila(Producto elemento)
                {
                    return new Object[] { elemento.getNombre(), ((Articulo) elemento).getCategoria(),
                            PresentacionComercial.dinero(elemento.getPrecio()),
                            gestor.consultarInventario((Articulo) elemento) };
                }
            };
        } else
        {
            catalogo = new TablaDeportiva<Producto>("Producto", "Tipo", "Precio unitario", "Alérgenos")
            {
                @Override
                protected Object[] crearFila(Producto elemento)
                {
                    return new Object[] { elemento.getNombre(), PresentacionComercial.tipo(elemento),
                            PresentacionComercial.dinero(elemento.getPrecio()),
                            PresentacionComercial.alergenos(elemento) };
                }
            };
            catalogo.control(new JLabel("Tipo de producto"));
            catalogo.control(tipo);
            tipo.addActionListener(this);
        }
        agregar = catalogo.accion("Agregar al carrito", AGREGAR, this);
        cambiar = carrito.accion("Cambiar cantidad", CAMBIAR, this);
        quitar = carrito.accion("Quitar del carrito", QUITAR, this);
        revisar = carrito.accion("Revisar compra", COMPRAR, this);
        carrito.control(subtotal);
        catalogo.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelCatalogoCompras.this.actualizarAcciones();
            }
        });
        carrito.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelCatalogoCompras.this.actualizarAcciones();
            }
        });

        JSplitPane vistas = new JSplitPane(JSplitPane.VERTICAL_SPLIT, catalogo, carrito);
        vistas.setResizeWeight(0.54);
        add(vistas);
        actualizarCatalogo();
        actualizarCarrito();
    }

    private void actualizarCatalogo()
    {
        catalogo.cargar(productosVisibles());
        actualizarAcciones();
    }

    private boolean corresponde(Producto producto)
    {
        if (rubro == RubroVenta.TIENDA)
            return producto instanceof Articulo;
        if (!(producto instanceof ProductoCafeteria))
            return false;
        if ("Bebidas".equals(tipo.valor()))
            return producto instanceof Bebida;
        if ("Snacks".equals(tipo.valor()))
            return producto instanceof Snack;
        return true;
    }

    private void actualizarCarrito()
    {
        List<DetalleVenta> detalles = detalles();
        carrito.cargar(detalles);
        subtotal.setText("Subtotal · " + PresentacionComercial.dinero(calcularSubtotal(detalles)));
        actualizarAcciones();
    }

    private List<DetalleVenta> detalles()
    {
        List<DetalleVenta> resultado = new ArrayList<>();
        for (Map.Entry<Producto, Integer> entry : cantidades.entrySet())
        {
            resultado.add(new DetalleVenta(entry.getValue(), entry.getKey()));
        }
        return resultado;
    }

    private void actualizarAcciones()
    {
        Producto producto = catalogo.seleccion();
        agregar.setEnabled(producto != null && disponibles(producto) > cantidades.getOrDefault(producto, 0));
        DetalleVenta linea = carrito.seleccion();
        cambiar.setEnabled(linea != null && disponibles(linea.getProducto()) > 0);
        quitar.setEnabled(linea != null);
        revisar.setEnabled(!cantidades.isEmpty());
    }

    private int disponibles(Producto producto)
    {
        return producto instanceof Articulo ? gestor.consultarInventario(((Articulo) producto))
                : Integer.MAX_VALUE;
    }

    private void agregar()
    {
        Producto producto = catalogo.seleccion();
        int enCarrito = cantidades.getOrDefault(producto, 0);
        int disponibles = disponibles(producto) - enCarrito;
        if (disponibles <= 0)
            return;
        editarCantidad(producto, "Agregar al carrito", 1, disponibles, enCarrito);
    }

    private void cambiar()
    {
        DetalleVenta linea = carrito.seleccion();
        int disponibles = disponibles(linea.getProducto());
        if (disponibles <= 0)
            return;
        editarCantidad(linea.getProducto(), "Cambiar cantidad", Math.min(linea.getCantidad(), disponibles),
                disponibles, 0);
    }

    private void editarCantidad(Producto producto, String titulo, int inicial, int maximo, int yaAgregado)
    {
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Producto", new JLabel(producto.getNombre()));
        formulario.agregar("Precio unitario", new JLabel(PresentacionComercial.dinero(producto.getPrecio())));
        if (!producto.getDescripcion().isBlank())
        {
            JTextArea descripcion = new JTextArea(producto.getDescripcion(), 2, 26);
            descripcion.setEditable(false);
            descripcion.setLineWrap(true);
            descripcion.setWrapStyleWord(true);
            formulario.agregar("Descripción", descripcion);
        }
        if (producto instanceof Articulo)
            formulario.agregar("Unidades disponibles", new JLabel(String.valueOf(maximo)));
        else
            formulario.agregar("Alérgenos", new JLabel(PresentacionComercial.alergenos(producto)));
        JSpinner cantidad = FormularioDeportivo.entero(inicial, 1, maximo);
        formulario.agregar("Cantidad", cantidad);
        while (formulario.aceptar(this, titulo))
        {
            try
            {
                cantidades.put(producto, yaAgregado + FormularioDeportivo.valorEntero(cantidad));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            actualizarCarrito();
            break;
        }
    }

    private void quitar()
    {
        cantidades.remove(carrito.seleccion().getProducto());
        actualizarCarrito();
    }

    private void comprar()
    {
        Venta venta = new DialogoConfirmarCompra(sesion, gestor, rubro).confirmar(this, detalles());
        if (venta == null)
            return;
        cantidades.clear();
        actualizarCatalogo();
        actualizarCarrito();
        JOptionPane.showMessageDialog(this, "Total · " + PresentacionComercial.dinero(venta.getTotal())
                + "\nPuntos ganados · " + venta.getPuntosGanados(), "Compra registrada",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private List<Producto> productosVisibles()
    {
        List<Producto> resultado = new ArrayList<>();
        for (Producto producto : gestor.getProductos())
        {
            if (!corresponde(producto))
                continue;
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

    private double calcularSubtotal(List<DetalleVenta> detalles)
    {
        java.util.DoubleSummaryStatistics totales = new java.util.DoubleSummaryStatistics();
        for (DetalleVenta detalleVenta : detalles)
        {
            totales.accept(detalleVenta.getSubtotal());
        }
        return totales.getSum();
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == tipo)
        {
            actualizarCatalogo();
            return;
        }
        String comando = evento.getActionCommand();
        if (AGREGAR.equals(comando))
        {
            agregar();
        } else if (CAMBIAR.equals(comando))
        {
            cambiar();
        } else if (QUITAR.equals(comando))
        {
            quitar();
        } else if (COMPRAR.equals(comando))
        {
            comprar();
        }
    }
}
