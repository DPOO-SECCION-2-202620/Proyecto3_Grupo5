package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.util.Comparator;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import club.interfaz.deportes.PresentacionDeportiva;
import club.interfaz.deportes.TablaDeportiva;
import club.personal.Empleado;
import club.tienda.BonoDescuento;
import club.tienda.CodigoDescuento;
import club.tienda.GestorTienda;
import club.usuarios.Usuario;

final class PanelBeneficios extends JPanel {

    private final Usuario usuario;
    private final JLabel saldo = new JLabel();
    private final TablaDeportiva<BonoDescuento> bonos = new TablaDeportiva<>(b -> new Object[] {
            b.getId(), PresentacionComercial.dinero(b.getValor()), PresentacionDeportiva.fecha(b.getFechaObtencion()), b.getEstado()
    }, "Bono", "Valor", "Fecha de obtención", "Estado");

    PanelBeneficios(Usuario usuario, GestorTienda gestor) {
        super(new BorderLayout());
        this.usuario = usuario;
        bonos.control(saldo);
        if (usuario instanceof Empleado) {
            TablaDeportiva<CodigoDescuento> codigos = new TablaDeportiva<>(c -> new Object[] {
                    c.getCodigo(), Math.round(c.porcentajePara(usuario) * 100) + " %"
            }, "Mi código de descuento", "Descuento propio en tienda");
            codigos.cargar(gestor.getCodigos().stream().filter(c -> c.getPropietario() == usuario)
                    .sorted(Comparator.comparing(CodigoDescuento::getCodigo)).toList());
            JSplitPane detalle = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bonos, codigos);
            detalle.setResizeWeight(0.62);
            add(detalle);
        } else {
            add(bonos);
        }
        refrescar();
    }

    void refrescar() {
        saldo.setText("Saldo de fidelidad · " + PresentacionComercial.puntos(usuario) + " puntos");
        bonos.cargar(usuario.getBonos().stream().sorted(Comparator.comparing(BonoDescuento::getFechaObtencion).reversed()).toList());
    }
}
