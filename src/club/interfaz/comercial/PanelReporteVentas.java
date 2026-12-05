package club.interfaz.comercial;

import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.reportes.PeriodoReporte;
import club.reportes.RubroVenta;
import club.tienda.GestorTienda;

final class PanelReporteVentas extends JPanel {

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final Selector<RubroVenta> rubro = new Selector<>(Arrays.asList(RubroVenta.values()), PresentacionComercial::rubro);
    private final Selector<PeriodoReporte> periodo = new Selector<>(Arrays.asList(PeriodoReporte.values()), PanelReporteVentas::nombrePeriodo);
    private final JTextField fecha = new JTextField(LocalDate.now().toString(), 12);
    private final JLabel alcance = new JLabel();
    private final JLabel total = new JLabel();

    PanelReporteVentas(SesionActual sesion, GestorTienda gestor) {
        super(new BorderLayout(0, 22));
        this.sesion = sesion;
        this.gestor = gestor;
        setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 26));

        FormularioDeportivo filtros = new FormularioDeportivo();
        filtros.agregar("Rubro", rubro);
        filtros.agregar("Periodo", periodo);
        filtros.agregar("Fecha de referencia (AAAA-MM-DD)", fecha);
        JButton consultar = new JButton("Consultar ventas");
        consultar.addActionListener(e -> refrescar());
        fecha.addActionListener(e -> refrescar());
        rubro.addActionListener(e -> refrescar());
        periodo.addActionListener(e -> refrescar());
        filtros.agregar("", consultar);
        add(filtros, BorderLayout.NORTH);

        JPanel resultado = new JPanel(new BorderLayout(0, 8));
        total.setFont(total.getFont().deriveFont(Font.BOLD, 24f));
        resultado.add(alcance, BorderLayout.NORTH);
        resultado.add(total, BorderLayout.CENTER);
        JPanel resultadoSuperior = new JPanel(new BorderLayout());
        resultadoSuperior.add(resultado, BorderLayout.NORTH);
        add(resultadoSuperior, BorderLayout.CENTER);
        refrescar();
    }

    void refrescar() {
        try {
            LocalDate referencia = FormularioDeportivo.fecha(fecha);
            double ventas = sesion.consolidarVentas(gestor, rubro.valor(), periodo.valor(), referencia);
            alcance.setText(PresentacionComercial.rubro(rubro.valor()) + " · " + nombrePeriodo(periodo.valor())
                    + " · Referencia " + referencia);
            total.setText("Total de ventas · " + PresentacionComercial.dinero(ventas));
        } catch (IllegalArgumentException | IllegalStateException error) {
            alcance.setText(error.getMessage());
            total.setText("");
        }
    }

    private static String nombrePeriodo(PeriodoReporte periodo) {
        return switch (periodo) {
            case DIARIO -> "Diario";
            case SEMANAL -> "Semanal";
            case MENSUAL -> "Mensual";
        };
    }
}
