package club.interfaz.torneos;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import club.interfaz.deportes.TablaDeportiva;
import club.torneos.EncuentroTorneo;
import club.torneos.HistorialTorneo;
import club.torneos.InscripcionTorneo;
import club.torneos.TipoTorneo;
import club.torneos.TorneoInterno;
import club.torneos.UnidadParticipacion;

final class PanelDetalleTorneo extends JPanel
{

    private final JLabel ficha = new JLabel("Selecciona un torneo");
    private final JLabel miInscripcion = new JLabel();
    private final TablaDeportiva<InscripcionTorneo> participantes = new TablaDeportiva<InscripcionTorneo>(
            "Participante", "Inscripción", "Cupo", "Tarifa aplicada", "Premio en efectivo")
    {
        @Override
        protected Object[] crearFila(InscripcionTorneo inscripcion)
        {
            return new Object[] { PresentacionTorneo.participante(inscripcion.getUnidadParticipacion()),
                    inscripcion.isActiva() ? "Activa" : "Cancelada",
                    inscripcion.esPreferencial() ? "Preferencial" : "Regular",
                    PresentacionTorneo.tarifa(inscripcion.getTarifaPagada()), premio(inscripcion) };
        }
    };
    private final TablaDeportiva<EncuentroTorneo> encuentros = new TablaDeportiva<EncuentroTorneo>(
            "Primer participante", "Segundo participante", "Resultado")
    {
        @Override
        protected Object[] crearFila(EncuentroTorneo elemento)
        {
            return new Object[] { PresentacionTorneo.participante(elemento.getUnidad1()),
                    PresentacionTorneo.participante(elemento.getUnidad2()),
                    elemento.tieneResultado() ? elemento.getPuntaje1() + " – " + elemento.getPuntaje2()
                            : "Pendiente" };
        }
    };
    private final TablaDeportiva<Map.Entry<UnidadParticipacion, Integer>> posiciones = new TablaDeportiva<Map.Entry<UnidadParticipacion, Integer>>(
            "Participante", "Puntos")
    {
        @Override
        protected Object[] crearFila(Map.Entry<UnidadParticipacion, Integer> elemento)
        {
            return new Object[] { PresentacionTorneo.participante(elemento.getKey()), elemento.getValue() };
        }
    };

    PanelDetalleTorneo()
    {
        super(new BorderLayout());
        JPanel encabezado = new JPanel(new BorderLayout(0, 4));
        encabezado.setBorder(BorderFactory.createEmptyBorder(8, 12, 6, 12));
        encabezado.add(ficha, BorderLayout.NORTH);
        encabezado.add(miInscripcion, BorderLayout.SOUTH);
        JTabbedPane tablas = new JTabbedPane();
        tablas.addTab("Participantes", participantes);
        tablas.addTab("Encuentros", encuentros);
        tablas.addTab("Posiciones", posiciones);
        add(encabezado, BorderLayout.NORTH);
        add(tablas, BorderLayout.CENTER);
    }

    void mostrar(TorneoInterno torneo, Object usuario)
    {
        if (torneo == null)
        {
            ficha.setText("Selecciona un torneo");
            miInscripcion.setText("");
            participantes.cargar(List.of());
            encuentros.cargar(List.of());
            posiciones.cargar(List.of());
            return;
        }
        int preferenciales = torneo.getCuposPreferenciales();
        ficha.setText("Torneo #" + torneo.getId() + " · " + torneo.getFormato() + " · Tarifa general "
                + PresentacionTorneo.tarifa(torneo.getTarifa()) + " · "
                + (torneo.getCuposDisponibles() - preferenciales) + " cupos regulares y " + preferenciales
                + " preferenciales de " + torneo.getCupos());
        InscripcionTorneo inscripcion = torneo.getInscripcion(usuario);
        miInscripcion.setText(inscripcion == null ? ""
                : "Mi inscripción · " + PresentacionTorneo.participante(inscripcion.getUnidadParticipacion())
                        + " · " + (inscripcion.esPreferencial() ? "Cupo preferencial" : "Cupo regular")
                        + " · Tarifa " + PresentacionTorneo.tarifa(inscripcion.getTarifaPagada()));
        var historial = torneo.getHistorial();
        participantes.cargar(historial.getInscripciones());
        encuentros.cargar(historial.getEncuentros());
        posiciones.cargar(posicionesOrdenadas(historial));
    }

    private static String premio(InscripcionTorneo inscripcion)
    {
        if (inscripcion.getTorneo().getTipo() != TipoTorneo.COMPETITIVO)
            return "—";
        return inscripcion.puedeRecibirPremio() ? "Elegible" : "Sin premio en efectivo";
    }

    private List<Map.Entry<UnidadParticipacion, Integer>> posicionesOrdenadas(HistorialTorneo historial)
    {
        List<Map.Entry<UnidadParticipacion, Integer>> resultado = new ArrayList<>();
        for (Map.Entry<UnidadParticipacion, Integer> entry : historial.getPosiciones().entrySet())
        {
            resultado.add(entry);
        }
        resultado.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));
        return resultado;
    }
}
