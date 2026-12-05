package club.interfaz.comercial;

import java.awt.CardLayout;
import java.awt.Component;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import club.acceso.SesionActual;
import club.instalaciones.Instalacion;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.reportes.RubroVenta;
import club.tienda.BonoDescuento;
import club.tienda.CodigoDescuento;
import club.tienda.DetalleVenta;
import club.tienda.GestorTienda;
import club.tienda.Venta;
import club.tienda.VentaCafeteria;
import club.tienda.VentaTienda;
import club.usuarios.Usuario;

final class DialogoConfirmarCompra {

    private enum Descuento { NINGUNO, BONO, CODIGO }

    private record LugarConsumo(Instalacion instalacion) {
        String nombre() {
            return instalacion == null ? "En cafetería" : instalacion.getNombre();
        }
    }

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final Usuario comprador;
    private final RubroVenta rubro;
    private final FormularioDeportivo formulario = new FormularioDeportivo();
    private final Selector<Descuento> descuento;
    private final Selector<BonoDescuento> bono;
    private final JTextField codigo = new JTextField(18);
    private final JSpinner puntos;
    private final Selector<LugarConsumo> lugar;
    private final JSpinner propina = new JSpinner(new SpinnerNumberModel(10.0, 0.0, 100.0, 1.0));

    DialogoConfirmarCompra(SesionActual sesion, GestorTienda gestor, RubroVenta rubro) {
        this.sesion = sesion;
        this.gestor = gestor;
        this.rubro = rubro;
        comprador = sesion.obtenerComprador();

        List<BonoDescuento> disponibles = comprador.getBonosDisponibles();
        bono = new Selector<>(disponibles, b -> b.getId() + " · " + PresentacionComercial.dinero(b.getValor()));
        List<Descuento> descuentos = new ArrayList<>(List.of(Descuento.NINGUNO));
        if (!disponibles.isEmpty()) descuentos.add(Descuento.BONO);
        if (rubro == RubroVenta.TIENDA) descuentos.add(Descuento.CODIGO);
        descuento = new Selector<>(descuentos, d -> switch (d) {
            case NINGUNO -> "Sin descuento";
            case BONO -> "Bono de torneo";
            case CODIGO -> "Código de empleado";
        });
        CardLayout opciones = new CardLayout();
        JPanel detalleDescuento = new JPanel(opciones);
        detalleDescuento.add(new JPanel(), Descuento.NINGUNO.name());
        detalleDescuento.add(bono, Descuento.BONO.name());
        detalleDescuento.add(codigo, Descuento.CODIGO.name());
        descuento.addActionListener(e -> opciones.show(detalleDescuento, descuento.valor().name()));
        bono.getAccessibleContext().setAccessibleName("Bono de torneo disponible");
        codigo.getAccessibleContext().setAccessibleName("Código de empleado");
        formulario.agregar("Descuento", descuento);
        formulario.agregar("", detalleDescuento);

        List<LugarConsumo> lugares = new ArrayList<>(List.of(new LugarConsumo(null)));
        if (rubro == RubroVenta.CAFETERIA) {
            Instalacion.getInstalaciones().values().stream().sorted(Comparator.comparing(Instalacion::getNombre))
                    .map(LugarConsumo::new).forEach(lugares::add);
        }
        lugar = new Selector<>(lugares, LugarConsumo::nombre);
        if (rubro == RubroVenta.CAFETERIA) {
            formulario.agregar("Lugar de consumo", lugar);
            formulario.agregar("Propina (%)", propina);
        }

        int saldo = PresentacionComercial.puntos(comprador);
        puntos = FormularioDeportivo.entero(0, 0, saldo);
        formulario.agregar("Puntos a redimir (" + saldo + " disponibles)", puntos);
    }

    Venta confirmar(Component padre, List<DetalleVenta> detalles) {
        while (JOptionPane.showConfirmDialog(padre, formulario, "Configurar compra", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Venta venta = rubro == RubroVenta.TIENDA ? new VentaTienda(comprador)
                    : new VentaCafeteria(comprador, lugar.valor().instalacion());
            try {
                detalles.forEach(venta::agregarDetalle);
                List<String> alergenos = prepararCafeteria(venta);
                aplicarDescuento(venta);
                double total = venta.liquidar();
                int aUsar = FormularioDeportivo.valorEntero(puntos);
                if (aUsar > total) throw new IllegalArgumentException("El total de esta compra permite usar hasta "
                        + (int) Math.floor(total) + " puntos.");
                venta.redimirPuntos(aUsar);
                venta.liquidar();
                venta.asignarPuntos();
                if (!revisar(padre, venta, alergenos)) return null;
                sesion.registrarVenta(gestor, venta);
                return venta;
            } catch (IllegalArgumentException | IllegalStateException error) {
                JOptionPane.showMessageDialog(padre, error.getMessage(), "Revisar compra", JOptionPane.WARNING_MESSAGE);
            } finally {
                // La reserva del bono existe solo mientras se confirma esta versión de la compra.
                if (!venta.estaConfirmada() && venta.getBonoAplicado() != null) {
                    venta.getBonoAplicado().cancelarReserva(venta);
                }
            }
        }
        return null;
    }

    private List<String> prepararCafeteria(Venta venta) {
        if (!(venta instanceof VentaCafeteria cafeteria)) return List.of();
        try {
            propina.commitEdit();
        } catch (ParseException error) {
            throw new IllegalArgumentException("Ingresa una propina entre 0 y 100 %.");
        }
        cafeteria.ajustarPropina(((Number) propina.getValue()).doubleValue() / 100.0);
        return cafeteria.informarAlergenos();
    }

    private void aplicarDescuento(Venta venta) {
        switch (descuento.valor()) {
            case BONO -> venta.aplicarBono(bono.requerido("Selecciona un bono disponible."));
            case CODIGO -> {
                String texto = codigo.getText().strip();
                CodigoDescuento elegido = gestor.getCodigos().stream().filter(c -> c.getCodigo().equals(texto))
                        .findFirst().orElseThrow(() -> new IllegalArgumentException("El código de descuento no existe."));
                ((VentaTienda) venta).aplicarCodigo(elegido);
            }
            case NINGUNO -> { }
        }
    }

    private boolean revisar(Component padre, Venta venta, List<String> alergenos) {
        FormularioDeportivo resumen = new FormularioDeportivo();
        String articulos = String.join("\n", venta.getDetalleVentas().stream().map(d -> d.getCantidad() + " × "
                + d.getProducto().getNombre() + "   " + PresentacionComercial.dinero(d.getSubtotal())).toList());
        JTextArea productos = texto(articulos, Math.min(5, venta.getDetalleVentas().size()));
        resumen.agregar("Productos", new JScrollPane(productos));
        if (venta instanceof VentaCafeteria cafeteria) {
            resumen.agregar("Lugar de consumo", new JLabel(lugar.valor().nombre()));
            resumen.agregar("Alérgenos", texto(alergenos.isEmpty() ? "Sin alérgenos registrados" : String.join(", ", alergenos), 2));
            resumen.agregar("Propina", new JLabel(PresentacionComercial.dinero(cafeteria.getPropina())));
        }
        resumen.agregar("Subtotal", new JLabel(PresentacionComercial.dinero(venta.getSubtotal())));
        resumen.agregar("Impuestos", new JLabel(PresentacionComercial.dinero(venta.getImpuestos())));
        resumen.agregar("Descuento", new JLabel(PresentacionComercial.dinero(venta.getDescuentos())));
        resumen.agregar("Puntos a redimir", new JLabel(String.valueOf(venta.getPuntosRedimidos())));
        resumen.agregar("Puntos a ganar", new JLabel(String.valueOf(venta.getPuntosGanados())));
        resumen.agregar("Total", new JLabel(PresentacionComercial.dinero(venta.getTotal())));
        return JOptionPane.showOptionDialog(padre, resumen, "Revisar compra", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new Object[] { "Confirmar compra", "Volver al carrito" },
                "Volver al carrito") == JOptionPane.OK_OPTION;
    }

    private static JTextArea texto(String contenido, int filas) {
        JTextArea texto = new JTextArea(contenido, filas, 28);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        return texto;
    }
}
