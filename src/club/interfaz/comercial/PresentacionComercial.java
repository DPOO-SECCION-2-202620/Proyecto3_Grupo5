package club.interfaz.comercial;

import java.text.NumberFormat;
import java.util.Locale;

import club.personal.Empleado;
import club.reportes.RubroVenta;
import club.tienda.Bebida;
import club.tienda.Producto;
import club.tienda.Snack;
import club.usuarios.Socio;
import club.usuarios.Usuario;

final class PresentacionComercial
{

    private PresentacionComercial()
    {
    }

    static String dinero(double valor)
    {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).format(valor);
    }

    static String rubro(RubroVenta rubro)
    {
        return rubro == RubroVenta.TIENDA ? "Tienda" : "Cafetería";
    }

    static String tipo(Producto producto)
    {
        if (producto instanceof Bebida)
            return ((Bebida) producto).esCaliente() ? "Bebida caliente" : "Bebida fría";
        if (producto instanceof Snack)
            return "Snack";
        return "Producto de cafetería";
    }

    static String alergenos(Producto producto)
    {
        if (producto instanceof Snack && !((Snack) producto).getAlergenos().isEmpty())
            return String.join(", ", ((Snack) producto).getAlergenos());
        return "Sin alérgenos registrados";
    }

    static int puntos(Usuario usuario)
    {
        if (usuario instanceof Socio)
            return ((Socio) usuario).getSaldoFidelidad().getPuntos();
        return ((Empleado) usuario).getSaldoFidelidad().getPuntos();
    }
}
