package club.interfaz.deportes;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.AbstractTableModel;

public abstract class TablaDeportiva<T> extends JPanel
{

    private final JTable tabla;
    private final AbstractTableModel modelo;
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING));
    private final JLabel estado = new JLabel("Sin registros");

    protected abstract Object[] crearFila(T elemento);

    private List<T> filas = List.of();
    private List<Object[]> celdas = List.of();

    public TablaDeportiva(String... titulos)
    {
        super(new BorderLayout(0, 6));
        modelo = new AbstractTableModel()
        {
            @Override
            public int getRowCount()
            {
                return celdas.size();
            }

            @Override
            public int getColumnCount()
            {
                return titulos.length;
            }

            @Override
            public String getColumnName(int columna)
            {
                return titulos[columna];
            }

            @Override
            public Object getValueAt(int fila, int columna)
            {
                return celdas.get(fila)[columna];
            }
        };
        tabla = new JTable(modelo)
        {
            @Override
            public String getToolTipText(MouseEvent e)
            {
                int fila = rowAtPoint(e.getPoint());
                int columna = columnAtPoint(e.getPoint());
                if (fila < 0 || columna < 0)
                    return null;
                Object valor = getValueAt(fila, columna);
                return valor == null ? null : " " + valor;
            }
        };
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        tabla.setPreferredScrollableViewportSize(new Dimension(720, 250));
        tabla.setRowHeight(23);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(acciones, BorderLayout.NORTH);
        add(estado, BorderLayout.SOUTH);
    }

    public JButton accion(String texto, String comando, ActionListener listener)
    {
        JButton boton = new JButton(texto);
        boton.setActionCommand(comando);
        boton.addActionListener(listener);
        acciones.add(boton);
        return boton;
    }

    public JButton accion(String texto, Runnable alPulsar)
    {
        JButton boton = new JButton(texto);
        boton.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                alPulsar.run();
            }
        });
        acciones.add(boton);
        return boton;
    }

    public void control(java.awt.Component componente)
    {
        acciones.add(componente);
    }

    public void alSeleccionar(Runnable accion)
    {
        tabla.getSelectionModel().addListSelectionListener(new ListSelectionListener()
        {
            @Override
            public void valueChanged(ListSelectionEvent e)
            {
                if (!e.getValueIsAdjusting())
                    accion.run();
            }
        });
    }

    public T seleccion()
    {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= tabla.getRowSorter().getViewRowCount())
            return null;
        int indice = tabla.convertRowIndexToModel(fila);
        return indice < filas.size() ? filas.get(indice) : null;
    }

    public void cargar(List<T> datos)
    {
        T anterior = seleccion();
        tabla.clearSelection();
        filas = List.copyOf(datos);
        celdas = crearFilas();
        modelo.fireTableDataChanged();
        estado.setVisible(filas.isEmpty());
        int indice = anterior == null ? -1 : filas.indexOf(anterior);
        if (indice < 0 && !filas.isEmpty())
            indice = 0;
        if (indice >= 0)
        {
            int vista = tabla.convertRowIndexToView(indice);
            tabla.setRowSelectionInterval(vista, vista);
        }
    }

    private List<Object[]> crearFilas()
    {
        List<Object[]> resultado = new ArrayList<>();
        for (T elemento : filas)
        {
            resultado.add(crearFila(elemento));
        }
        return resultado;
    }
}
