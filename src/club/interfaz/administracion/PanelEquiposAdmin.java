package club.interfaz.administracion;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionEquipo;
import club.acceso.SesionActual;
import club.deportes.Categoria;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;

final class PanelEquiposAdmin extends JPanel implements ActionListener
{

    private static final String CREAR = "crear";
    private static final String DAR_DE_BAJA = "darDeBaja";

    private final SesionActual sesion;
    private final Selector<String> estado = new Selector<String>(List.of("Todos", "Activos", "Dados de baja"));
    private final TablaDeportiva<Equipo> equipos = new TablaDeportiva<Equipo>("Equipo", "Deporte", "Categoría",
            "Jugadores", "Cupo máximo", "Habilitados", "Estado")
    {
        @Override
        protected Object[] crearFila(Equipo equipo)
        {
            return new Object[] { equipo.getNombre(), equipo.getDeporte().getNombre(), equipo.getCategoria(),
                    equipo.getNomina().size(), equipo.getCupoMaximo(), equipo.getJugadoresHabilitados().size(),
                    equipo.isActivo() ? "Activo" : "Dado de baja" };
        }
    };
    private final TablaDeportiva<InscripcionEquipo> nomina = new TablaDeportiva<InscripcionEquipo>("Jugador",
            "Posición", "Camiseta")
    {
        @Override
        protected Object[] crearFila(InscripcionEquipo inscripcion)
        {
            return new Object[] { inscripcion.getSocio().getEmail(), inscripcion.getPosicion(),
                    inscripcion.getNumeroCamiseta() };
        }
    };
    private final JButton darDeBaja;

    PanelEquiposAdmin(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        equipos.control(new JLabel("Estado"));
        equipos.control(estado);
        equipos.accion("Crear equipo", CREAR, this);
        darDeBaja = equipos.accion("Dar de baja equipo", DAR_DE_BAJA, this);
        nomina.control(new JLabel("Nómina del equipo seleccionado"));
        equipos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelEquiposAdmin.this.actualizarDetalle();
            }
        });
        estado.addActionListener(this);
        JSplitPane panel = new JSplitPane(JSplitPane.VERTICAL_SPLIT, equipos, nomina);
        panel.setResizeWeight(0.56);
        add(panel);
        refrescar();
    }

    void refrescar()
    {
        equipos.cargar(equiposPorEstado());
        actualizarDetalle();
    }

    private void actualizarDetalle()
    {
        Equipo equipo = equipos.seleccion();
        nomina.cargar(equipo == null ? List.of() : equipo.getNomina());
        darDeBaja.setEnabled(equipo != null && equipo.isActivo());
    }

    private void crear()
    {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField nombre = new JTextField(22);
        Selector<DeporteConjunto> deporte = new Selector<DeporteConjunto>(deportesDeConjunto())
        {
            @Override
            protected String describir(DeporteConjunto elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<Categoria> categoria = new Selector<Categoria>(Arrays.asList(Categoria.values()));
        JSpinner cupo = FormularioDeportivo.entero(15, 1, 40);
        JLabel rango = new JLabel();
        class MostrarRangoListener implements ActionListener
        {
            public void mostrarRango()
            {
                rango.setText(deporte.valor() == null ? "Selecciona el deporte"
                        : "Cupo permitido · " + deporte.valor().getMinimoJugadores() + " a 40");
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                mostrarRango();
            }
        }
        MostrarRangoListener alMostrarRango = new MostrarRangoListener();
        deporte.addActionListener(alMostrarRango);
        alMostrarRango.mostrarRango();
        formulario.agregar("Nombre", nombre);
        formulario.agregar("Deporte", deporte);
        formulario.agregar("Categoría", categoria);
        formulario.agregar("Cupo máximo", cupo);
        formulario.agregar("", rango);
        while (formulario.aceptar(this, "Crear equipo"))
        {
            try
            {
                sesion.crearEquipo(nombre.getText().strip(), categoria.valor(),
                        FormularioDeportivo.valorEntero(cupo), deporte.requerido("Selecciona un deporte."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void darDeBaja()
    {
        Equipo equipo = equipos.seleccion();
        if (JOptionPane.showConfirmDialog(this, "¿Dar de baja a " + equipo.getNombre() + "?", "Dar de baja equipo",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
        {
            sesion.darDeBaja(equipo);
            refrescar();
        }
    }

    private List<DeporteConjunto> deportesDeConjunto()
    {
        List<DeporteConjunto> resultado = new ArrayList<>();
        for (Deporte deporte : Deporte.getDeportesRegistrados().values())
        {
            if (deporte instanceof DeporteConjunto)
            {
                resultado.add((DeporteConjunto) deporte);
            }
        }
        resultado.sort(new Comparator<DeporteConjunto>()
        {
            @Override
            public int compare(DeporteConjunto primero, DeporteConjunto segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private List<Equipo> equiposPorEstado()
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : Equipo.getEquiposRegistrados().values())
        {
            if ("Todos".equals(estado.valor()) || equipo.isActivo() == "Activos".equals(estado.valor()))
            {
                resultado.add(equipo);
            }
        }
        resultado.sort(new Comparator<Equipo>()
        {
            @Override
            public int compare(Equipo primero, Equipo segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == estado)
        {
            refrescar();
            return;
        }
        String comando = evento.getActionCommand();
        if (CREAR.equals(comando))
        {
            crear();
        } else if (DAR_DE_BAJA.equals(comando))
        {
            darDeBaja();
        }
    }
}
