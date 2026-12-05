package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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

final class PanelBeneficios extends JPanel
{

    private final Usuario usuario;
    private final JLabel saldo = new JLabel();
    private final TablaDeportiva<BonoDescuento> bonos = new TablaDeportiva<BonoDescuento>("Bono", "Valor",
            "Fecha de obtención", "Estado")
    {
        @Override
        protected Object[] crearFila(BonoDescuento bono)
        {
            return new Object[] { bono.getId(), PresentacionComercial.dinero(bono.getValor()),
                    PresentacionDeportiva.fecha(bono.getFechaObtencion()), bono.getEstado() };
        }
    };

    PanelBeneficios(Usuario usuario, GestorTienda gestor)
    {
        super(new BorderLayout());
        this.usuario = usuario;
        bonos.control(saldo);
        if (usuario instanceof Empleado)
        {
            TablaDeportiva<CodigoDescuento> codigos = new TablaDeportiva<CodigoDescuento>("Mi código de descuento",
                    "Descuento propio en tienda")
            {
                @Override
                protected Object[] crearFila(CodigoDescuento elemento)
                {
                    return new Object[] { elemento.getCodigo(),
                            Math.round(elemento.porcentajePara(usuario) * 100) + " %" };
                }
            };
            codigos.cargar(codigosDelUsuario(gestor, usuario));
            JSplitPane detalle = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bonos, codigos);
            detalle.setResizeWeight(0.62);
            add(detalle);
        } else
        {
            add(bonos);
        }
        refrescar();
    }

    void refrescar()
    {
        saldo.setText("Saldo de fidelidad · " + PresentacionComercial.puntos(usuario) + " puntos");
        bonos.cargar(bonosPorFecha());
    }

    private List<BonoDescuento> bonosPorFecha()
    {
        List<BonoDescuento> resultado = new ArrayList<>();
        for (BonoDescuento bonoDescuento : usuario.getBonos())
        {
            resultado.add(bonoDescuento);
        }
        resultado.sort(new Comparator<BonoDescuento>()
        {
            @Override
            public int compare(BonoDescuento primero, BonoDescuento segundo)
            {
                return segundo.getFechaObtencion().compareTo(primero.getFechaObtencion());
            }
        });
        return resultado;
    }

    private List<CodigoDescuento> codigosDelUsuario(GestorTienda gestor, Usuario usuario)
    {
        List<CodigoDescuento> resultado = new ArrayList<>();
        for (CodigoDescuento codigoDescuento : gestor.getCodigos())
        {
            if (codigoDescuento.getPropietario() == usuario)
            {
                resultado.add(codigoDescuento);
            }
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
}
