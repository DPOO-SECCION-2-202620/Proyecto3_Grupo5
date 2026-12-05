package club.interfaz.comercial;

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

import club.acceso.SesionActual;
import club.interfaz.deportes.FormularioDeportivo;
import club.interfaz.deportes.FormularioDeportivo.Selector;
import club.interfaz.deportes.TablaDeportiva;
import club.tienda.Articulo;
import club.tienda.GestorTienda;
import club.tienda.Inventario;
import club.tienda.Producto;
import club.tienda.UbicacionInventario;

final class PanelInventario extends JPanel implements ActionListener
{

    private static final String REABASTECER = "reabastecer";
    private static final String TRASLADAR = "trasladar";
    private static final String REGISTRAR_UBICACION = "registrarUbicacion";

    private static final class Filtro<T>
    {
        private final T valor;
        private final String nombre;

        private Filtro(T valor, String nombre)
        {
            this.valor = valor;
            this.nombre = nombre;
        }

        public T valor()
        {
            return valor;
        }

        public String nombre()
        {
            return nombre;
        }

        @Override
        public boolean equals(Object otro)
        {
            if (!(otro instanceof Filtro<?>))
                return false;
            Filtro<?> opcion = (Filtro<?>) otro;
            return java.util.Objects.equals(valor, opcion.valor)
                    && java.util.Objects.equals(nombre, opcion.nombre);
        }

        @Override
        public int hashCode()
        {
            return java.util.Objects.hash(valor, nombre);
        }
    }

    private final SesionActual sesion;
    private final GestorTienda gestor;
    private final TablaDeportiva<Inventario> existencias = new TablaDeportiva<Inventario>("Artículo", "Categoría",
            "Ubicación", "Unidades disponibles")
    {
        @Override
        protected Object[] crearFila(Inventario inscripcion)
        {
            return new Object[] { inscripcion.getArticulo().getNombre(), inscripcion.getArticulo().getCategoria(),
                    inscripcion.getUbicacion().getNombre(), inscripcion.consultarCantidad() };
        }
    };
    private final Selector<Filtro<Articulo>> filtroArticulo = new Selector<Filtro<Articulo>>(List.of())
    {
        @Override
        protected String describir(Filtro<Articulo> elemento)
        {
            return elemento.nombre();
        }
    };
    private final Selector<Filtro<UbicacionInventario>> filtroUbicacion = new Selector<Filtro<UbicacionInventario>>(
            List.of())
    {
        @Override
        protected String describir(Filtro<UbicacionInventario> elemento)
        {
            return elemento.nombre();
        }
    };
    private final JButton traslado;
    private final JLabel total = new JLabel();

    PanelInventario(SesionActual sesion, GestorTienda gestor)
    {
        super(new BorderLayout());
        this.sesion = sesion;
        this.gestor = gestor;
        existencias.control(new JLabel("Artículo"));
        existencias.control(filtroArticulo);
        existencias.control(new JLabel("Ubicación"));
        existencias.control(filtroUbicacion);
        existencias.accion("Reabastecer", REABASTECER, this);
        traslado = existencias.accion("Trasladar", TRASLADAR, this);
        existencias.accion("Registrar ubicación", REGISTRAR_UBICACION, this);
        filtroArticulo.addActionListener(this);
        filtroUbicacion.addActionListener(this);
        existencias.alSeleccionar(new Runnable()
        {
            @Override
            public void run()
            {
                PanelInventario.this.actualizarAcciones();
            }
        });
        add(existencias, BorderLayout.CENTER);
        total.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 12, 12));
        add(total, BorderLayout.SOUTH);
        recargarFiltros();
    }

    void recargarFiltros()
    {
        Filtro<Articulo> articuloSeleccionado = filtroArticulo.valor();
        Filtro<UbicacionInventario> ubicacionSeleccionada = filtroUbicacion.valor();
        List<Filtro<Articulo>> articulos = new ArrayList<>(List.of(new Filtro<>(null, "Todos")));
        agregarArticulos(articulos);
        List<Filtro<UbicacionInventario>> ubicaciones = new ArrayList<>(List.of(new Filtro<>(null, "Todas")));
        agregarUbicaciones(ubicaciones);
        filtroArticulo.cargar(articulos);
        filtroUbicacion.cargar(ubicaciones);
        if (articulos.contains(articuloSeleccionado))
            filtroArticulo.setSelectedItem(articuloSeleccionado);
        if (ubicaciones.contains(ubicacionSeleccionada))
            filtroUbicacion.setSelectedItem(ubicacionSeleccionada);
        refrescar();
    }

    private void refrescar()
    {
        Articulo articulo = filtroArticulo.valor() == null ? null : filtroArticulo.valor().valor();
        UbicacionInventario ubicacion = filtroUbicacion.valor() == null ? null : filtroUbicacion.valor().valor();
        List<Inventario> visibles = inventariosVisibles(articulo, ubicacion);
        existencias.cargar(visibles);
        if (articulos().isEmpty() || gestor.getUbicaciones().isEmpty())
        {
            total.setText("Para reabastecer, registra un artículo en Catálogo y una ubicación de inventario.");
        } else
        {
            total.setText("Unidades en la vista · " + contarUnidades(visibles));
        }
        actualizarAcciones();
    }

    private void actualizarAcciones()
    {
        Inventario origen = existencias.seleccion();
        traslado.setEnabled(
                origen != null && origen.consultarCantidad() > 0 && gestor.getUbicaciones().size() > 1);
    }

    private List<Articulo> articulos()
    {
        List<Articulo> resultado = new ArrayList<>();
        for (Producto producto : gestor.getProductos())
        {
            if (producto instanceof Articulo)
            {
                resultado.add((Articulo) producto);
            }
        }
        resultado.sort(new Comparator<Articulo>()
        {
            @Override
            public int compare(Articulo primero, Articulo segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private List<UbicacionInventario> ubicaciones()
    {
        List<UbicacionInventario> resultado = new ArrayList<>();
        for (UbicacionInventario ubicacionInventario : gestor.getUbicaciones())
        {
            resultado.add(ubicacionInventario);
        }
        resultado.sort(new Comparator<UbicacionInventario>()
        {
            @Override
            public int compare(UbicacionInventario primero, UbicacionInventario segundo)
            {
                return primero.getNombre().compareTo(segundo.getNombre());
            }
        });
        return resultado;
    }

    private void reabastecer()
    {
        Selector<Articulo> articulo = new Selector<Articulo>(articulos())
        {
            @Override
            protected String describir(Articulo elemento)
            {
                return elemento.getNombre();
            }
        };
        Selector<UbicacionInventario> ubicacion = new Selector<UbicacionInventario>(ubicaciones())
        {
            @Override
            protected String describir(UbicacionInventario elemento)
            {
                return elemento.getNombre();
            }
        };
        Inventario seleccionado = existencias.seleccion();
        if (seleccionado != null)
        {
            articulo.setSelectedItem(seleccionado.getArticulo());
            ubicacion.setSelectedItem(seleccionado.getUbicacion());
        }
        JSpinner cantidad = FormularioDeportivo.entero(1, 1, Integer.MAX_VALUE);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Artículo", articulo);
        formulario.agregar("Ubicación", ubicacion);
        formulario.agregar("Cantidad a ingresar", cantidad);
        while (formulario.aceptar(this, "Reabastecer inventario"))
        {
            try
            {
                sesion.reabastecerInventario(gestor, articulo.requerido("Selecciona un artículo."),
                        ubicacion.requerido("Selecciona una ubicación."),
                        FormularioDeportivo.valorEntero(cantidad));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void trasladar()
    {
        Inventario origen = existencias.seleccion();
        Selector<UbicacionInventario> destino = new Selector<UbicacionInventario>(destinosDisponibles(origen))
        {
            @Override
            protected String describir(UbicacionInventario elemento)
            {
                return elemento.getNombre();
            }
        };
        JSpinner cantidad = FormularioDeportivo.entero(1, 1, origen.consultarCantidad());
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Artículo", new JLabel(origen.getArticulo().getNombre()));
        formulario.agregar("Ubicación de origen", new JLabel(origen.getUbicacion().getNombre()));
        formulario.agregar("Ubicación de destino", destino);
        formulario.agregar("Cantidad a trasladar (" + origen.consultarCantidad() + " disponibles)", cantidad);
        while (formulario.aceptar(this, "Trasladar inventario"))
        {
            try
            {
                sesion.trasladarInventario(gestor, origen,
                        destino.requerido("Selecciona la ubicación de destino."),
                        FormularioDeportivo.valorEntero(cantidad));
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            refrescar();
            break;
        }
    }

    private void registrarUbicacion()
    {
        JTextField id = new JTextField(14);
        JTextField nombre = new JTextField(22);
        FormularioDeportivo formulario = new FormularioDeportivo();
        formulario.agregar("Identificador", id);
        formulario.agregar("Nombre de la ubicación", nombre);
        while (formulario.aceptar(this, "Registrar ubicación"))
        {
            try
            {
                sesion.registrarUbicacionInventario(gestor, id.getText().strip(), nombre.getText().strip());
            } catch (IllegalArgumentException | IllegalStateException error)
            {
                formulario.mostrarError(this, error);
                continue;
            }
            recargarFiltros();
            break;
        }
    }

    private List<Inventario> inventariosVisibles(Articulo articulo, UbicacionInventario ubicacion)
    {
        List<Inventario> resultado = new ArrayList<>();
        for (Inventario inventario : gestor.consultarInventarios())
        {
            if ((articulo == null || articulo == inventario.getArticulo())
                    && (ubicacion == null || ubicacion == inventario.getUbicacion()))
            {
                resultado.add(inventario);
            }
        }
        resultado.sort(new Comparator<Inventario>()
        {
            @Override
            public int compare(Inventario primero, Inventario segundo)
            {
                int orden = primero.getArticulo().getNombre().compareTo(segundo.getArticulo().getNombre());
                if (orden != 0)
                    return orden;
                return primero.getUbicacion().getNombre().compareTo(segundo.getUbicacion().getNombre());
            }
        });
        return resultado;
    }

    private List<UbicacionInventario> destinosDisponibles(Inventario origen)
    {
        List<UbicacionInventario> resultado = new ArrayList<>();
        for (UbicacionInventario ubicacionInventario : ubicaciones())
        {
            if (ubicacionInventario != origen.getUbicacion())
            {
                resultado.add(ubicacionInventario);
            }
        }
        return resultado;
    }

    private long contarUnidades(List<Inventario> visibles)
    {
        long total = 0;
        for (Inventario inventario : visibles)
        {
            total += inventario.consultarCantidad();
        }
        return total;
    }

    private void agregarArticulos(List<Filtro<Articulo>> articulos)
    {
        for (Articulo articulo : articulos())
        {
            articulos.add(new Filtro<>(articulo, articulo.getNombre()));
        }
    }

    private void agregarUbicaciones(List<Filtro<UbicacionInventario>> ubicaciones)
    {
        for (UbicacionInventario ubicacionInventario : ubicaciones())
        {
            ubicaciones.add(new Filtro<>(ubicacionInventario, ubicacionInventario.getNombre()));
        }
    }

    @Override
    public void actionPerformed(ActionEvent evento)
    {
        if (evento.getSource() == filtroArticulo || evento.getSource() == filtroUbicacion)
        {
            refrescar();
            return;
        }
        String comando = evento.getActionCommand();
        if (REABASTECER.equals(comando))
        {
            reabastecer();
        } else if (TRASLADAR.equals(comando))
        {
            trasladar();
        } else if (REGISTRAR_UBICACION.equals(comando))
        {
            registrarUbicacion();
        }
    }
}
