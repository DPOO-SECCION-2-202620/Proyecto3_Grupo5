package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import club.Inscripciones.InscripcionEquipo;
import club.acceso.SesionActual;
import club.deportes.Deporte;
import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.usuarios.Socio;

final class PanelEquiposSocio extends JPanel implements ActionListener
{

    private static final String INSCRIBIR = "inscribir";
    private static final String CAMBIAR_CAMISETA = "cambiarCamiseta";
    private static final String CAMBIAR_POSICION = "cambiarPosicion";
    private static final String REGISTRAR_NACIMIENTO = "registrarNacimiento";

    private final SesionActual sesion;
    private final Socio socio;
    private final TablaDeportiva<InscripcionEquipo> equipos = new TablaDeportiva<InscripcionEquipo>("Equipo",
            "Deporte", "Categoría", "Camiseta", "Posición")
    {
        @Override
        protected Object[] crearFila(InscripcionEquipo inscripcion)
        {
            return new Object[] { inscripcion.getEquipo().getNombre(),
                    inscripcion.getEquipo().getDeporte().getNombre(), inscripcion.getEquipo().getCategoria(),
                    inscripcion.getNumeroCamiseta(), inscripcion.getPosicion() };
        }
    };
    private final JLabel perfil = new JLabel();
    private final JButton registrarNacimiento;
    private final JButton cambiarCamiseta;
    private final JButton cambiarPosicion;

    PanelEquiposSocio(SesionActual sesion)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        socio = (Socio) sesion.getUsuarioActual();
        equipos.accion("Inscribirme en un equipo", INSCRIBIR, this);
        cambiarCamiseta = equipos.accion("Cambiar camiseta", CAMBIAR_CAMISETA, this);
        cambiarPosicion = equipos.accion("Cambiar posición", CAMBIAR_POSICION, this);
        registrarNacimiento = equipos.accion("Registrar nacimiento", REGISTRAR_NACIMIENTO, this);
        equipos.control(perfil);
        equipos.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelEquiposSocio.this.actualizarAcciones();
            }
        });
        add(equipos);
        refrescar();
    }

    private void refrescar()
    {
        perfil.setText(
                "Nacimiento · " + (socio.getFechaNacimiento() == null ? "Pendiente" : socio.getFechaNacimiento())
                        + "     Suspensión · " + socio.getSuspensionRestante());
        registrarNacimiento.setEnabled(socio.getFechaNacimiento() == null);
        equipos.cargar(socio.getInscripciones());
        actualizarAcciones();
    }

    private void actualizarAcciones()
    {
        boolean seleccionado = equipos.seleccion() != null;
        cambiarCamiseta.setEnabled(seleccionado);
        cambiarPosicion.setEnabled(seleccionado);
    }

    private boolean registrarNacimiento()
    {
        FormularioDeportivo formulario = new FormularioDeportivo();
        JTextField nacimiento = new JTextField(12);
        formulario.agregar("Fecha de nacimiento (AAAA-MM-DD)", nacimiento);
        boolean registrado = false;
        while (formulario.aceptar(this, "Registrar fecha de nacimiento"))
        {
            try
            {
                sesion.registrarFechaNacimiento(FormularioDeportivo.fecha(nacimiento));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            registrado = true;
            break;
        }
        if (registrado)
            refrescar();
        return registrado;
    }

    private void inscribir()
    {
        if (socio.getFechaNacimiento() == null && !registrarNacimiento())
            return;
        List<DeporteConjunto> disponibles = deportesDeConjunto();
        Selector<DeporteConjunto> deporte = new Selector<DeporteConjunto>(disponibles)
        {
            @Override
            protected String describir(DeporteConjunto elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<Equipo> equipo = new Selector<Equipo>(List.of())
        {
            @Override
            protected String describir(Equipo e)
            {
                return e.getNombre() + " · " + e.getCategoria() + " · " + e.getCuposDisponibles() + " cupos";
            }
        };
        Selector<Enum<?>> posicion = new Selector<Enum<?>>(List.of());
        JSpinner camiseta = FormularioDeportivo.entero(1, 0, Integer.MAX_VALUE);
        class ActualizarListener implements ActionListener
        {
            public void actualizar()
            {
                DeporteConjunto elegido = deporte.valor();
                equipo.cargar(elegido == null ? List.of() : equiposPorNombre(elegido));
                posicion.cargar(elegido == null ? List.of() : elegido.getPosiciones());
            }

            @Override
            public void actionPerformed(ActionEvent evento)
            {
                actualizar();
            }
        }
        ActualizarListener alActualizar = new ActualizarListener();
        deporte.addActionListener(alActualizar);
        alActualizar.actualizar();

        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Deporte", deporte);
        formulario.agregar("Equipo disponible", equipo);
        formulario.agregar("Posición", posicion);
        formulario.agregar("Camiseta", camiseta);
        while (formulario.aceptar(this, "Inscribirme en un equipo"))
        {
            try
            {
                sesion.inscribirEnEquipo(
                        equipo.requerido("No hay equipos disponibles para esta categoría y deporte."),
                        posicion.requerido("Selecciona una posición."), FormularioDeportivo.valorEntero(camiseta));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void cambiarCamiseta()
    {
        InscripcionEquipo inscripcion = equipos.seleccion();
        JSpinner camiseta = FormularioDeportivo.entero(inscripcion.getNumeroCamiseta(), 0, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Nuevo dorsal", camiseta);
        while (formulario.aceptar(this, "Cambiar camiseta"))
        {
            try
            {
                sesion.actualizarNumeroCamiseta(inscripcion, FormularioDeportivo.valorEntero(camiseta));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void cambiarPosicion()
    {
        InscripcionEquipo inscripcion = equipos.seleccion();
        DeporteConjunto deporte = (DeporteConjunto) inscripcion.getEquipo().getDeporte();
        Selector<Enum<?>> posicion = new Selector<Enum<?>>(deporte.getPosiciones());
        posicion.setSelectedItem(inscripcion.getPosicion());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Nueva posición", posicion);
        while (formulario.aceptar(this, "Cambiar posición"))
        {
            try
            {
                sesion.actualizarPosicion(inscripcion, posicion.requerido("Selecciona una posición."));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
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

    private List<Equipo> equiposPorNombre(DeporteConjunto elegido)
    {
        List<Equipo> resultado = new ArrayList<>();
        for (Equipo equipo : sesion.consultarEquiposDisponibles(elegido))
        {
            resultado.add(equipo);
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
        String comando = evento.getActionCommand();
        if (INSCRIBIR.equals(comando))
        {
            inscribir();
        } else if (CAMBIAR_CAMISETA.equals(comando))
        {
            cambiarCamiseta();
        } else if (CAMBIAR_POSICION.equals(comando))
        {
            cambiarPosicion();
        } else if (REGISTRAR_NACIMIENTO.equals(comando))
        {
            registrarNacimiento();
        }
    }
}
