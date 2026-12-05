package club.interfaz.comercial;

import javax.swing.JTabbedPane;

import club.acceso.SesionActual;
import club.tienda.GestorTienda;

public final class PanelGestionComercial extends JTabbedPane {

    public PanelGestionComercial(SesionActual sesion, GestorTienda gestor) {
        PanelInventario inventario = new PanelInventario(sesion, gestor);
        addTab("Inventario", inventario);
        addTab("Catálogo y códigos", new PanelCatalogoAdmin(sesion, gestor));
        addTab("Sugerencias", new PanelSugerencias(sesion, gestor));
        PanelReporteVentas ventas = new PanelReporteVentas(sesion, gestor);
        addTab("Reporte de ventas", ventas);
        addChangeListener(e -> {
            if (getSelectedComponent() == ventas) ventas.refrescar();
            if (getSelectedComponent() == inventario) inventario.recargarFiltros();
        });
    }
}
