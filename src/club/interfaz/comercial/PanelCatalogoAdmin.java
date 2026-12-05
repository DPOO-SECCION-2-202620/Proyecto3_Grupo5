package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.text.ParseException;
import java.util.Arrays;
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

final class PanelCatalogoAdmin extends JPanel {

    private enum TipoProducto { ARTICULO, BEBIDA, SNACK }

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final TablaDeportiva<Producto> catalogo = new TablaDeportiva<>(p -> new Object[] {
            p.getNombre(), p instanceof Articulo articulo ? articulo.getCategoria() : PresentacionComercial.tipo(p),
            PresentacionComercial.dinero(p.getPrecio()), p.getDescripcion()
    }, "Producto", "Tipo o categoría", "Precio unitario", "Descripción");
    private final TablaDeportiva<CodigoDescuento> codigos = new TablaDeportiva<>(c -> new Object[] {
            c.getCodigo(), c.getPropietario().getEmail(), Math.round(c.porcentajePara(c.getPropietario()) * 100) + " %"
    }, "Código de tienda", "Empleado", "Descuento propio");

    PanelCatalogoAdmin(SesionActual sesion, GestorTienda gestor) {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        catalogo.accion("Registrar producto", this::registrarProducto);
        codigos.accion("Asignar código de empleado", this::asignarCodigo);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, catalogo, codigos);
        panel.setResizeWeight(0.6);
        add(panel);
        refrescar();
    }

    private void refrescar() {
        catalogo.cargar(gestor.getProductos().stream().sorted(Comparator.comparing(Producto::getNombre)).toList());
        codigos.cargar(gestor.getCodigos().stream().sorted(Comparator.comparing(CodigoDescuento::getCodigo)).toList());
    }

    private void registrarProducto() {
        Selector<TipoProducto> tipo = new Selector<>(List.of(TipoProducto.values()), t -> switch (t) {
            case ARTICULO -> "Artículo deportivo";
            case BEBIDA -> "Bebida";
            case SNACK -> "Snack";
        });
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
        tipo.addActionListener(e -> tipoDetalle.show(detalle, tipo.valor().name()));

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Tipo", tipo);
        formulario.agregar("Nombre", nombre);
        formulario.agregar("Descripción", descripcion);
        formulario.agregar("Precio (COP)", precio);
        formulario.agregar("", detalle);
        if (formulario.confirmar(this, "Registrar producto", () -> {
            String nombreProducto = nombre.getText().strip();
            String descripcionProducto = descripcion.getText().strip();
            double valor = leerPrecio(precio);
            Producto producto = switch (tipo.valor()) {
                case ARTICULO -> {
                    String clase = categoria.getText().strip();
                    if (clase.isEmpty()) throw new IllegalArgumentException("Ingresa la categoría del artículo.");
                    yield new Articulo(nombreProducto, descripcionProducto, valor, clase);
                }
                case BEBIDA -> new Bebida(nombreProducto, descripcionProducto, valor, caliente.isSelected());
                case SNACK -> new Snack(nombreProducto, descripcionProducto, valor, Arrays.stream(alergenos.getText().split(","))
                        .map(String::strip).filter(a -> !a.isEmpty()).distinct().toList());
            };
            sesion.registrarProducto(gestor, producto);
        })) refrescar();
    }

    private void asignarCodigo() {
        Selector<Empleado> empleado = new Selector<>(RepositorioUsuarios.getRepositorioUsuarios().values().stream()
                .filter(Usuario::isActivo).filter(Empleado.class::isInstance).map(Empleado.class::cast)
                .sorted(Comparator.comparing(Usuario::getEmail)).toList(), Usuario::getEmail);
        JTextField codigo = new JTextField(18);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Empleado", empleado);
        formulario.agregar("Código", codigo);
        if (formulario.confirmar(this, "Asignar código de empleado", () -> sesion.registrarCodigoEmpleado(gestor,
                codigo.getText().strip(), empleado.requerido("Selecciona un empleado activo.")))) refrescar();
    }

    private static JPanel campo(String etiqueta, JTextField valor) {
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar(etiqueta, valor);
        return formulario;
    }

    private static double leerPrecio(JSpinner campo) {
        try {
            campo.commitEdit();
            return ((Number) campo.getValue()).doubleValue();
        } catch (ParseException error) {
            throw new IllegalArgumentException("Ingresa un precio válido.");
        }
    }
}
