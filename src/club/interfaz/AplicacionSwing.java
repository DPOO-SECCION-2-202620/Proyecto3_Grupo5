package club.interfaz;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import club.ClubDeportivoSeneca;
import club.persistencia.PersistenciaException;

public final class AplicacionSwing
{

    private AplicacionSwing()
    {
    }

    public static void main(String[] args)
    {
        ClubDeportivoSeneca club;
        try
        {
            club = new ClubDeportivoSeneca();
        } catch (PersistenciaException error)
        {
            SwingUtilities.invokeLater(new Runnable()
            {
                @Override
                public void run()
                {
                    JOptionPane.showMessageDialog(null, error.getMessage(), "No se pudo abrir el club",
                            JOptionPane.ERROR_MESSAGE);
                }
            });
            return;
        }

        SwingUtilities.invokeLater(new Runnable()
        {
            @Override
            public void run()
            {
                new VentanaPrincipal(club).setVisible(true);
            }
        });
    }
}
