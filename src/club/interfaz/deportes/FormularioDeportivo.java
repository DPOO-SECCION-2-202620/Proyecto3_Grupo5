package club.interfaz.deportes;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SpinnerNumberModel;

import club.usuarios.Usuario;

public final class FormularioDeportivo extends JPanel
{

    private int fila;

    public FormularioDeportivo()
    {
        super(new GridBagLayout());
    }

    public void agregar(String texto, JComponent campo)
    {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = fila++;
        posicion.anchor = GridBagConstraints.FIRST_LINE_START;
        posicion.insets = new Insets(4, 4, 4, 10);
        add(etiqueta, posicion);

        posicion.gridx = 1;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        add(campo, posicion);
    }

    public FechaHora agregarFechaHora(String etiqueta, LocalDateTime inicial)
    {
        JTextField dia = new JTextField(inicial.toLocalDate().toString(), 12);
        JTextField hora = new JTextField(inicial.format(DateTimeFormatter.ofPattern("HH:mm")), 8);
        agregar(etiqueta + " · Fecha (AAAA-MM-DD)", dia);
        agregar(etiqueta + " · Hora (HH:mm)", hora);
        return new FechaHora(dia, hora);
    }

    public static final class FechaHora
    {
        private final JTextField dia;
        private final JTextField hora;

        public FechaHora(JTextField dia, JTextField hora)
        {
            this.dia = dia;
            this.hora = hora;
        }

        public JTextField dia()
        {
            return dia;
        }

        public JTextField hora()
        {
            return hora;
        }

        @Override
        public boolean equals(Object otro)
        {
            if (!(otro instanceof FechaHora))
                return false;
            FechaHora opcion = (FechaHora) otro;
            return java.util.Objects.equals(dia, opcion.dia) && java.util.Objects.equals(hora, opcion.hora);
        }

        @Override
        public int hashCode()
        {
            return java.util.Objects.hash(dia, hora);
        }

        public LocalDateTime valor()
        {
            return fechaHora(dia, hora);
        }
    }

    private String titulo;

    public boolean aceptar(Component padre, String titulo)
    {
        this.titulo = titulo;
        return JOptionPane.showConfirmDialog(padre, this, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    public void mostrarError(Component padre, RuntimeException error)
    {
        JOptionPane.showMessageDialog(padre, error.getMessage(), titulo, JOptionPane.ERROR_MESSAGE);
    }

    public static JSpinner entero(int inicial, int minimo, int maximo)
    {
        JSpinner campo = new JSpinner(new SpinnerNumberModel(inicial, minimo, maximo, 1));
        campo.setEditor(new JSpinner.NumberEditor(campo, "0"));
        return campo;
    }

    public static int valorEntero(JSpinner campo)
    {
        try
        {
            campo.commitEdit();
            return (Integer) campo.getValue();
        } catch (java.text.ParseException error)
        {
            throw new IllegalArgumentException("Ingresa un número entero dentro del rango permitido.");
        }
    }

    public static LocalDate fecha(JTextField campo)
    {
        try
        {
            return LocalDate.parse(campo.getText().strip());
        } catch (DateTimeParseException error)
        {
            throw new IllegalArgumentException("Usa el formato AAAA-MM-DD para la fecha.");
        }
    }

    public static LocalDateTime fechaHora(JTextField dia, JTextField hora)
    {
        LocalDate fecha = fecha(dia);
        try
        {
            return fecha.atTime(LocalTime.parse(hora.getText().strip()));
        } catch (DateTimeParseException error)
        {
            throw new IllegalArgumentException("Usa una hora válida en formato HH:mm.");
        }
    }

    public static class Selector<T> extends JComboBox<T>
    {

        public Selector(List<? extends T> valores)
        {
            DefaultListCellRenderer renderer = new DefaultListCellRenderer();
            setRenderer(new ListCellRenderer<T>()
            {
                @Override
                public Component getListCellRendererComponent(JList<? extends T> lista, T valor, int indice,
                        boolean seleccionado, boolean foco)
                {
                    return renderer.getListCellRendererComponent(lista, valor == null ? "" : describir(valor),
                            indice, seleccionado, foco);
                }
            });
            cargar(valores);
        }

        protected String describir(T valor)
        {
            if (valor instanceof Enum<?>)
                return ((Enum<?>) valor).name();
            return valor.toString();
        }

        public void cargar(List<? extends T> valores)
        {
            removeAllItems();
            for (T valor : valores)
            {
                addItem(valor);
            }
        }

        public T valor()
        {
            int indice = getSelectedIndex();
            return indice < 0 ? null : getItemAt(indice);
        }

        public T requerido(String mensaje)
        {
            T valor = valor();
            if (valor == null)
                throw new IllegalArgumentException(mensaje);
            return valor;
        }
    }

    public static <T extends Usuario> void mostrarCorreos(JList<T> lista)
    {
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        lista.setCellRenderer(new ListCellRenderer<T>()
        {
            @Override
            public Component getListCellRendererComponent(JList<? extends T> control, T valor, int indice,
                    boolean seleccionado, boolean foco)
            {
                return renderer.getListCellRendererComponent(control, valor == null ? "" : valor.getEmail(),
                        indice, seleccionado, foco);
            }
        });
    }
}
