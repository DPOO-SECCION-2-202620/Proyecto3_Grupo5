package club.interfaz.comercial;

import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import club.acceso.SesionActual;
import club.personal.Empleado;
import club.reportes.RubroVenta;
import club.tienda.GestorTienda;

public final class PanelCompras extends JTabbedPane
{

    public PanelCompras(SesionActual sesion, GestorTienda gestor)
    {
        addTab("Artículos", new PanelCatalogoCompras(sesion, gestor, RubroVenta.TIENDA));
        addTab("Cafetería", new PanelCatalogoCompras(sesion, gestor, RubroVenta.CAFETERIA));
        PanelBeneficios beneficios = new PanelBeneficios(sesion.obtenerComprador(), gestor);
        addTab("Puntos y bonos", beneficios);
        if (sesion.getUsuarioActual() instanceof Empleado)
            addTab("Mis sugerencias", new PanelSugerencias(sesion, gestor));
        addChangeListener(new ChangeListener()
        {
            @Override
            public void stateChanged(ChangeEvent e)
            {
                if (getSelectedComponent() == beneficios)
                    beneficios.refrescar();
            }
        });
    }
}
