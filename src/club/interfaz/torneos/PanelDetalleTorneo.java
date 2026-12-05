package club.interfaz.torneos;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import club.interfaz.deportes.TablaDeportiva;
import club.torneos.EncuentroTorneo;
import club.torneos.InscripcionTorneo;
import club.torneos.TipoTorneo;
import club.torneos.TorneoInterno;
import club.torneos.UnidadParticipacion;

final class PanelDetalleTorneo extends JPanel {

    private final JLabel ficha = new JLabel("Selecciona un torneo");
    private final JLabel miInscripcion = new JLabel();
    private final TablaDeportiva<InscripcionTorneo> participantes = new TablaDeportiva<>(i -> new Object[] {
            PresentacionTorneo.participante(i.getUnidadParticipacion()), i.isActiva() ? "Activa" : "Cancelada",
            i.esPreferencial() ? "Preferencial" : "Regular", PresentacionTorneo.tarifa(i.getTarifaPagada()), premio(i)
    }, "Participante", "Inscripción", "Cupo", "Tarifa aplicada", "Premio en efectivo");
    private final TablaDeportiva<EncuentroTorneo> encuentros = new TablaDeportiva<>(e -> new Object[] {
            PresentacionTorneo.participante(e.getUnidad1()), PresentacionTorneo.participante(e.getUnidad2()),
            e.tieneResultado() ? e.getPuntaje1() + " – " + e.getPuntaje2() : "Pendiente"
    }, "Primer participante", "Segundo participante", "Resultado");
    private final TablaDeportiva<Map.Entry<UnidadParticipacion, Integer>> posiciones = new TablaDeportiva<>(p -> new Object[] {
            PresentacionTorneo.participante(p.getKey()), p.getValue()
    }, "Participante", "Puntos");

    PanelDetalleTorneo() {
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

    void mostrar(TorneoInterno torneo, Object usuario) {
        if (torneo == null) {
            ficha.setText("Selecciona un torneo");
            miInscripcion.setText("");
            participantes.cargar(List.of());
            encuentros.cargar(List.of());
            posiciones.cargar(List.of());
            return;
        }
        int preferenciales = torneo.getCuposPreferenciales();
        ficha.setText("Torneo #" + torneo.getId() + " · " + torneo.getFormato() + " · Tarifa general "
                + PresentacionTorneo.tarifa(torneo.getTarifa()) + " · " + (torneo.getCuposDisponibles() - preferenciales)
                + " cupos regulares y " + preferenciales + " preferenciales de " + torneo.getCupos());
        InscripcionTorneo inscripcion = torneo.getInscripcion(usuario);
        miInscripcion.setText(inscripcion == null ? "" : "Mi inscripción · "
                + PresentacionTorneo.participante(inscripcion.getUnidadParticipacion()) + " · "
                + (inscripcion.esPreferencial() ? "Cupo preferencial" : "Cupo regular") + " · Tarifa "
                + PresentacionTorneo.tarifa(inscripcion.getTarifaPagada()));
        var historial = torneo.getHistorial();
        participantes.cargar(historial.getInscripciones());
        encuentros.cargar(historial.getEncuentros());
        posiciones.cargar(historial.getPosiciones().entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).toList());
    }

    private static String premio(InscripcionTorneo inscripcion) {
        if (inscripcion.getTorneo().getTipo() != TipoTorneo.COMPETITIVO) return "—";
        return inscripcion.puedeRecibirPremio() ? "Elegible" : "Sin premio en efectivo";
    }
}
