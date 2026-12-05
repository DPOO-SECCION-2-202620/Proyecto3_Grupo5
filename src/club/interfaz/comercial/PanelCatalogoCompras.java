package club.interfaz.comercial;

import java.awt.BorderLayout;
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

final class PanelCatalogoCompras extends JPanel {

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final RubroVenta rubro;
    private final Map<Producto, Integer> cantidades = new LinkedHashMap<>();
    private final Selector<String> tipo = new Selector<>(List.of("Todos", "Bebidas", "Snacks"), valor -> valor);
    private final TablaDeportiva<Producto> catalogo;
    private final TablaDeportiva<DetalleVenta> carrito = new TablaDeportiva<>(d -> new Object[] {
            d.getProducto().getNombre(), PresentacionComercial.dinero(d.getPrecioUnitario()), d.getCantidad(),
            PresentacionComercial.dinero(d.getSubtotal())
    }, "Producto en el carrito", "Precio unitario", "Cantidad", "Subtotal");
    private final JLabel subtotal = new JLabel();
    private final JButton agregar;
    private final JButton cambiar;
    private final JButton quitar;
    private final JButton revisar;

    PanelCatalogoCompras(SesionActual sesion, GestorTienda gestor, RubroVenta rubro) {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        this.rubro = rubro;
        if (rubro == RubroVenta.TIENDA) {
            catalogo = new TablaDeportiva<>(p -> new Object[] { p.getNombre(), ((Articulo) p).getCategoria(),
                    PresentacionComercial.dinero(p.getPrecio()), gestor.consultarInventario((Articulo) p)
            }, "Artículo", "Categoría", "Precio unitario", "Existencias");
        } else {
            catalogo = new TablaDeportiva<>(p -> new Object[] { p.getNombre(), PresentacionComercial.tipo(p),
                    PresentacionComercial.dinero(p.getPrecio()), PresentacionComercial.alergenos(p)
            }, "Producto", "Tipo", "Precio unitario", "Alérgenos");
            catalogo.control(new JLabel("Tipo de producto"));
            catalogo.control(tipo);
            tipo.addActionListener(e -> actualizarCatalogo());
        }
        agregar = catalogo.accion("Agregar al carrito", this::agregar);
        cambiar = carrito.accion("Cambiar cantidad", this::cambiar);
        quitar = carrito.accion("Quitar del carrito", this::quitar);
        revisar = carrito.accion("Revisar compra", this::comprar);
        carrito.control(subtotal);
        catalogo.alSeleccionar(this::actualizarAcciones);
        carrito.alSeleccionar(this::actualizarAcciones);

        JSplitPane vistas = new JSplitPane(JSplitPane.VERTICAL_SPLIT, catalogo, carrito);
        vistas.setResizeWeight(0.54);
        add(vistas);
        actualizarCatalogo();
        actualizarCarrito();
    }

    private void actualizarCatalogo() {
        catalogo.cargar(gestor.getProductos().stream().filter(this::corresponde)
                .sorted(Comparator.comparing(Producto::getNombre)).toList());
        actualizarAcciones();
    }

    private boolean corresponde(Producto producto) {
        if (rubro == RubroVenta.TIENDA) return producto instanceof Articulo;
        if (!(producto instanceof ProductoCafeteria)) return false;
        return switch (tipo.valor()) {
            case "Bebidas" -> producto instanceof Bebida;
            case "Snacks" -> producto instanceof Snack;
            default -> true;
        };
    }

    private void actualizarCarrito() {
        List<DetalleVenta> detalles = detalles();
        carrito.cargar(detalles);
        subtotal.setText("Subtotal · " + PresentacionComercial.dinero(detalles.stream().mapToDouble(DetalleVenta::getSubtotal).sum()));
        actualizarAcciones();
    }

    private List<DetalleVenta> detalles() {
        return cantidades.entrySet().stream().map(e -> new DetalleVenta(e.getValue(), e.getKey())).toList();
    }

    private void actualizarAcciones() {
        Producto producto = catalogo.seleccion();
        agregar.setEnabled(producto != null && disponibles(producto) > cantidades.getOrDefault(producto, 0));
        DetalleVenta linea = carrito.seleccion();
        cambiar.setEnabled(linea != null && disponibles(linea.getProducto()) > 0);
        quitar.setEnabled(linea != null);
        revisar.setEnabled(!cantidades.isEmpty());
    }

    private int disponibles(Producto producto) {
        return producto instanceof Articulo articulo ? gestor.consultarInventario(articulo) : Integer.MAX_VALUE;
    }

    private void agregar() {
        Producto producto = catalogo.seleccion();
        int enCarrito = cantidades.getOrDefault(producto, 0);
        int disponibles = disponibles(producto) - enCarrito;
        if (disponibles <= 0) return;
        editarCantidad(producto, "Agregar al carrito", 1, disponibles, enCarrito);
    }

    private void cambiar() {
        DetalleVenta linea = carrito.seleccion();
        int disponibles = disponibles(linea.getProducto());
        if (disponibles <= 0) return;
        editarCantidad(linea.getProducto(), "Cambiar cantidad", Math.min(linea.getCantidad(), disponibles), disponibles, 0);
    }

    private void editarCantidad(Producto producto, String titulo, int inicial, int maximo, int yaAgregado) {
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Producto", new JLabel(producto.getNombre()));
        formulario.agregar("Precio unitario", new JLabel(PresentacionComercial.dinero(producto.getPrecio())));
        if (!producto.getDescripcion().isBlank()) {
            JTextArea descripcion = new JTextArea(producto.getDescripcion(), 2, 26);
            descripcion.setEditable(false);
            descripcion.setLineWrap(true);
            descripcion.setWrapStyleWord(true);
            formulario.agregar("Descripción", descripcion);
        }
        if (producto instanceof Articulo) formulario.agregar("Unidades disponibles", new JLabel(String.valueOf(maximo)));
        else formulario.agregar("Alérgenos", new JLabel(PresentacionComercial.alergenos(producto)));
        JSpinner cantidad = FormularioDeportivo.entero(inicial, 1, maximo);
        formulario.agregar("Cantidad", cantidad);
        if (formulario.confirmar(this, titulo,
                () -> cantidades.put(producto, yaAgregado + FormularioDeportivo.valorEntero(cantidad)))) actualizarCarrito();
    }

    private void quitar() {
        cantidades.remove(carrito.seleccion().getProducto());
        actualizarCarrito();
    }

    private void comprar() {
        Venta venta = new DialogoConfirmarCompra(sesion, gestor, rubro).confirmar(this, detalles());
        if (venta == null) return;
        cantidades.clear();
        actualizarCatalogo();
        actualizarCarrito();
        JOptionPane.showMessageDialog(this, "Total · " + PresentacionComercial.dinero(venta.getTotal())
                + "\nPuntos ganados · " + venta.getPuntosGanados(), "Compra registrada", JOptionPane.INFORMATION_MESSAGE);
    }
}
