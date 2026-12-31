package icai.dtc.isw.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import icai.dtc.isw.domain.Customer;

/**
 * Muestra los puntos y el nivel del conductor y la lista de los que más han colaborado.
 */
public class PanelRanking extends JPanel {

    private static final int ANCHO = 340;
    private static final String FUENTE_EMOTICONOS = "Segoe UI Emoji";

    /**
     * Crea el panel.
     *
     * @param conductor conductor que ha iniciado sesión, con sus puntos
     * @param ranking conductores con más puntos, ya ordenados
     */
    public PanelRanking(Customer conductor, List<Customer> ranking) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        add(crearResumen(conductor));
        add(Box.createVerticalStrut(16));
        JLabel titulo = crearTexto("Conductores con más puntos", Font.BOLD, 15, JVentana.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(titulo);
        add(Box.createVerticalStrut(8));
        for (int i = 0; i < ranking.size(); i++) {
            Customer otro = ranking.get(i);
            add(crearFila(i + 1, otro, otro.getId().equals(conductor.getId())));
        }
        setPreferredSize(new Dimension(ANCHO, getPreferredSize().height));
    }

    private JPanel crearResumen(Customer conductor) {
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(crearTexto(conductor.getPuntos() + (conductor.getPuntos() == 1 ? " punto" : " puntos"), Font.BOLD, 20, JVentana.TEXTO));
        textos.add(crearTexto("Nivel " + conductor.getNivel().getNombre(), Font.PLAIN, 13, JVentana.TEXTO_SUAVE));

        JPanel resumen = new JVentana.PanelRedondeado(JVentana.FONDO, 16);
        resumen.setLayout(new BorderLayout(14, 0));
        resumen.setBorder(new EmptyBorder(12, 16, 12, 16));
        resumen.add(crearEmoticono(conductor, 30), BorderLayout.WEST);
        resumen.add(textos, BorderLayout.CENTER);
        return ajustarAlto(resumen);
    }

    private JPanel crearFila(int posicion, Customer conductor, boolean esElConductor) {
        JLabel lblPosicion = crearTexto(String.valueOf(posicion), Font.BOLD, 13, JVentana.TEXTO_SUAVE);
        lblPosicion.setHorizontalAlignment(SwingConstants.RIGHT);
        lblPosicion.setPreferredSize(new Dimension(18, 24));
        JPanel izquierda = new JPanel(new BorderLayout(10, 0));
        izquierda.setOpaque(false);
        izquierda.add(lblPosicion, BorderLayout.WEST);
        izquierda.add(crearEmoticono(conductor, 18), BorderLayout.CENTER);

        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setOpaque(false);
        fila.setBorder(new EmptyBorder(4, 0, 4, 4));
        fila.setToolTipText(conductor.getNivel().getNombre());
        fila.add(izquierda, BorderLayout.WEST);
        fila.add(crearTexto(conductor.getName(), esElConductor ? Font.BOLD : Font.PLAIN, 14,
                esElConductor ? JVentana.AZUL : JVentana.TEXTO), BorderLayout.CENTER);
        fila.add(crearTexto(conductor.getNivel().getNombre() + " · " + conductor.getPuntos(),
                Font.PLAIN, 13, JVentana.TEXTO_SUAVE), BorderLayout.EAST);
        return ajustarAlto(fila);
    }

    private JLabel crearTexto(String texto, int estilo, int tamano, Color color) {
        JLabel etiqueta = new JLabel();
        // Swing interpreta como HTML un nombre que empiece por <html>
        etiqueta.putClientProperty("html.disable", Boolean.TRUE);
        etiqueta.setText(texto);
        etiqueta.setFont(new Font(JVentana.FUENTE, estilo, tamano));
        etiqueta.setForeground(color);
        return etiqueta;
    }

    // En Windows los emoticonos tienen su propia fuente; en otros sistemas los resuelve la fuente genérica
    private JLabel crearEmoticono(Customer conductor, int tamano) {
        Font fuente = new Font(FUENTE_EMOTICONOS, Font.PLAIN, tamano);
        if (!fuente.getFamily().equals(FUENTE_EMOTICONOS)) {
            fuente = new Font(Font.DIALOG, Font.PLAIN, tamano);
        }
        JLabel etiqueta = new JLabel(conductor.getNivel().getEmoticono());
        etiqueta.setFont(fuente);
        etiqueta.setForeground(JVentana.TEXTO);
        etiqueta.setPreferredSize(new Dimension(tamano + 10, tamano + 8));
        return etiqueta;
    }

    private JPanel ajustarAlto(JPanel panel) {
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        return panel;
    }
}
