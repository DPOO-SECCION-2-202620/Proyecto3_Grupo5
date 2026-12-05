package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.tienda.Articulo;
import club.tienda.GestorTienda;
import club.tienda.Inventario;
import club.tienda.Producto;
import club.tienda.UbicacionInventario;

final class PanelInventario extends JPanel {

    private record Filtro<T>(T valor, String nombre) { }

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final TablaDeportiva<Inventario> existencias = new TablaDeportiva<>(i -> new Object[] {
            i.getArticulo().getNombre(), i.getArticulo().getCategoria(), i.getUbicacion().getNombre(), i.consultarCantidad()
    }, "Artículo", "Categoría", "Ubicación", "Unidades disponibles");
    private final Selector<Filtro<Articulo>> filtroArticulo = new Selector<>(List.of(), Filtro::nombre);
    private final Selector<Filtro<UbicacionInventario>> filtroUbicacion = new Selector<>(List.of(), Filtro::nombre);
    private final JButton traslado;
    private final JLabel total = new JLabel();

    PanelInventario(SesionActual sesion, GestorTienda gestor) {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        existencias.control(new JLabel("Artículo"));
        existencias.control(filtroArticulo);
        existencias.control(new JLabel("Ubicación"));
        existencias.control(filtroUbicacion);
        existencias.accion("Reabastecer", this::reabastecer);
        traslado = existencias.accion("Trasladar", this::trasladar);
        existencias.accion("Registrar ubicación", this::registrarUbicacion);
        filtroArticulo.addActionListener(e -> refrescar());
        filtroUbicacion.addActionListener(e -> refrescar());
        existencias.alSeleccionar(this::actualizarAcciones);
        add(existencias, BorderLayout.CENTER);
        total.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 12, 12));
        add(total, BorderLayout.SOUTH);
        recargarFiltros();
    }

    void recargarFiltros() {
        Filtro<Articulo> articuloSeleccionado = filtroArticulo.valor();
        Filtro<UbicacionInventario> ubicacionSeleccionada = filtroUbicacion.valor();
        List<Filtro<Articulo>> articulos = new ArrayList<>(List.of(new Filtro<>(null, "Todos")));
        articulos().stream().map(a -> new Filtro<>(a, a.getNombre())).forEach(articulos::add);
        List<Filtro<UbicacionInventario>> ubicaciones = new ArrayList<>(List.of(new Filtro<>(null, "Todas")));
        ubicaciones().stream().map(u -> new Filtro<>(u, u.getNombre())).forEach(ubicaciones::add);
        filtroArticulo.cargar(articulos);
        filtroUbicacion.cargar(ubicaciones);
        if (articulos.contains(articuloSeleccionado)) filtroArticulo.setSelectedItem(articuloSeleccionado);
        if (ubicaciones.contains(ubicacionSeleccionada)) filtroUbicacion.setSelectedItem(ubicacionSeleccionada);
        refrescar();
    }

    private void refrescar() {
        Articulo articulo = filtroArticulo.valor() == null ? null : filtroArticulo.valor().valor();
        UbicacionInventario ubicacion = filtroUbicacion.valor() == null ? null : filtroUbicacion.valor().valor();
        List<Inventario> visibles = gestor.consultarInventarios().stream()
                .filter(i -> (articulo == null || articulo == i.getArticulo()) && (ubicacion == null || ubicacion == i.getUbicacion()))
                .sorted(Comparator.comparing((Inventario i) -> i.getArticulo().getNombre()).thenComparing(i -> i.getUbicacion().getNombre()))
                .toList();
        existencias.cargar(visibles);
        if (articulos().isEmpty() || gestor.getUbicaciones().isEmpty()) {
            total.setText("Para reabastecer, registra un artículo en Catálogo y una ubicación de inventario.");
        } else {
            total.setText("Unidades en la vista · " + visibles.stream().mapToLong(Inventario::consultarCantidad).sum());
        }
        actualizarAcciones();
    }

    private void actualizarAcciones() {
        Inventario origen = existencias.seleccion();
        traslado.setEnabled(origen != null && origen.consultarCantidad() > 0 && gestor.getUbicaciones().size() > 1);
    }

    private List<Articulo> articulos() {
        return gestor.getProductos().stream().filter(Articulo.class::isInstance).map(Articulo.class::cast)
                .sorted(Comparator.comparing(Producto::getNombre)).toList();
    }

    private List<UbicacionInventario> ubicaciones() {
        return gestor.getUbicaciones().stream().sorted(Comparator.comparing(UbicacionInventario::getNombre)).toList();
    }

    private void reabastecer() {
        Selector<Articulo> articulo = new Selector<>(articulos(), Producto::getNombre);
        Selector<UbicacionInventario> ubicacion = new Selector<>(ubicaciones(), UbicacionInventario::getNombre);
        Inventario seleccionado = existencias.seleccion();
        if (seleccionado != null) {
            articulo.setSelectedItem(seleccionado.getArticulo());
            ubicacion.setSelectedItem(seleccionado.getUbicacion());
        }
        JSpinner cantidad = FormularioDeportivo.entero(1, 1, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Artículo", articulo);
        formulario.agregar("Ubicación", ubicacion);
        formulario.agregar("Cantidad a ingresar", cantidad);
        if (formulario.confirmar(this, "Reabastecer inventario", () -> sesion.reabastecerInventario(gestor,
                articulo.requerido("Selecciona un artículo."), ubicacion.requerido("Selecciona una ubicación."),
                FormularioDeportivo.valorEntero(cantidad)))) refrescar();
    }

    private void trasladar() {
        Inventario origen = existencias.seleccion();
        Selector<UbicacionInventario> destino = new Selector<>(ubicaciones().stream().filter(u -> u != origen.getUbicacion()).toList(),
                UbicacionInventario::getNombre);
        JSpinner cantidad = FormularioDeportivo.entero(1, 1, origen.consultarCantidad());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Artículo", new JLabel(origen.getArticulo().getNombre()));
        formulario.agregar("Ubicación de origen", new JLabel(origen.getUbicacion().getNombre()));
        formulario.agregar("Ubicación de destino", destino);
        formulario.agregar("Cantidad a trasladar (" + origen.consultarCantidad() + " disponibles)", cantidad);
        if (formulario.confirmar(this, "Trasladar inventario", () -> sesion.trasladarInventario(gestor, origen,
                destino.requerido("Selecciona la ubicación de destino."), FormularioDeportivo.valorEntero(cantidad)))) refrescar();
    }

    private void registrarUbicacion() {
        JTextField id = new JTextField(14);
        JTextField nombre = new JTextField(22);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Identificador", id);
        formulario.agregar("Nombre de la ubicación", nombre);
        if (formulario.confirmar(this, "Registrar ubicación", () -> sesion.registrarUbicacionInventario(gestor,
                id.getText().strip(), nombre.getText().strip()))) recargarFiltros();
    }
}
