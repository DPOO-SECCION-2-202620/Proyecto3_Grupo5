package club.interfaz.deportes;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

public final class FormularioDeportivo extends JPanel {

    private int fila;

    public FormularioDeportivo() {
        super(new GridBagLayout());
    }

    public void agregar(String texto, JComponent campo) {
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

    public FechaHora agregarFechaHora(String etiqueta, LocalDateTime inicial) {
        JTextField dia = new JTextField(inicial.toLocalDate().toString(), 12);
        JTextField hora = new JTextField(inicial.format(DateTimeFormatter.ofPattern("HH:mm")), 8);
        agregar(etiqueta + " · Fecha (AAAA-MM-DD)", dia);
        agregar(etiqueta + " · Hora (HH:mm)", hora);
        return new FechaHora(dia, hora);
    }

    public record FechaHora(JTextField dia, JTextField hora) {
        public LocalDateTime valor() {
            return fechaHora(dia, hora);
        }
    }

    public boolean confirmar(Component padre, String titulo, Runnable guardar) {
        while (JOptionPane.showConfirmDialog(padre, this, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                guardar.run();
                return true;
            } catch (IllegalArgumentException | IllegalStateException error) {
                JOptionPane.showMessageDialog(padre, error.getMessage(), titulo, JOptionPane.ERROR_MESSAGE);
            }
        }
        return false;
    }

    public static JSpinner entero(int inicial, int minimo, int maximo) {
        JSpinner campo = new JSpinner(new SpinnerNumberModel(inicial, minimo, maximo, 1));
        campo.setEditor(new JSpinner.NumberEditor(campo, "0"));
        return campo;
    }

    public static int valorEntero(JSpinner campo) {
        try {
            campo.commitEdit();
            return (Integer) campo.getValue();
        } catch (java.text.ParseException error) {
            throw new IllegalArgumentException("Ingresa un número entero dentro del rango permitido.");
        }
    }

    public static LocalDate fecha(JTextField campo) {
        try {
            return LocalDate.parse(campo.getText().strip());
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Usa el formato AAAA-MM-DD para la fecha.");
        }
    }

    public static LocalDateTime fechaHora(JTextField dia, JTextField hora) {
        LocalDate fecha = fecha(dia);
        try {
            return fecha.atTime(LocalTime.parse(hora.getText().strip()));
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Usa una hora válida en formato HH:mm.");
        }
    }

    public static final class Selector<T> extends JComboBox<T> {

        public Selector(List<? extends T> valores, Function<T, String> texto) {
            DefaultListCellRenderer renderer = new DefaultListCellRenderer();
            setRenderer((lista, valor, indice, seleccionado, foco) -> renderer
                    .getListCellRendererComponent(lista, valor == null ? "" : texto.apply(valor),
                            indice, seleccionado, foco));
            cargar(valores);
        }

        public void cargar(List<? extends T> valores) {
            removeAllItems();
            valores.forEach(this::addItem);
        }

        public T valor() {
            int indice = getSelectedIndex();
            return indice < 0 ? null : getItemAt(indice);
        }

        public T requerido(String mensaje) {
            T valor = valor();
            if (valor == null) throw new IllegalArgumentException(mensaje);
            return valor;
        }
    }

    public static <T> void mostrarNombres(JList<T> lista, Function<T, String> texto) {
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        lista.setCellRenderer((control, valor, indice, seleccionado, foco) -> renderer.getListCellRendererComponent(
                control, valor == null ? "" : texto.apply(valor), indice, seleccionado, foco));
    }
}
