package org.example.TLSTool;

import javax.swing.*;
import java.awt.*;

public class TLSTool extends JFrame {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
            new TLSTool().setVisible(true);
        });
    }

    public TLSTool() {
        super("TLS Tool");
        try {
            Image icon = Toolkit.getDefaultToolkit().getImage(getClass().getResource("/app_icon.png"));
            setIconImage(icon);
        } catch (Exception ignored) {}

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1020, 760);
        setLocationRelativeTo(null);

        applyDarkTheme();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("TLS Analyzer", new TLSHelloPanel());
        tabs.addTab("CIDR Calculator", new CidrPanel());
        tabs.addTab("Profile Explainer", new ProfileExplainerPanel());
        setContentPane(tabs);
    }

    /* =========================
       Shared UI helpers (unchanged)
       ========================= */

    private void applyDarkTheme() {
        Color bgDark = new Color(15, 22, 40);
        Color bgMid = new Color(20, 30, 60);
        Color field = new Color(25, 35, 65);
        Color btnBg = new Color(180, 200, 255);

        UIManager.put("Panel.background", bgDark);
        UIManager.put("OptionPane.background", bgDark);
        UIManager.put("TabbedPane.selected", bgMid);
        UIManager.put("TabbedPane.background", bgDark);
        UIManager.put("TabbedPane.foreground", Color.BLACK);
        UIManager.put("Button.background", btnBg);
        UIManager.put("Button.foreground", Color.BLACK);
        UIManager.put("Label.foreground", Color.WHITE);
        UIManager.put("TextArea.background", field);
        UIManager.put("TextArea.foreground", Color.WHITE);
        UIManager.put("TextField.background", field);
        UIManager.put("TextField.foreground", Color.WHITE);
        UIManager.put("TextField.caretForeground", Color.WHITE);
        UIManager.put("TextArea.caretForeground", Color.WHITE);
        UIManager.put("ScrollPane.background", bgDark);
    }

    /* package-private on purpose so tabs in same package can use them without changing behavior */

    static JScrollPane titled(JTextArea area, String title) {
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.WHITE),
                title,
                0, 0,
                new Font("SansSerif", Font.BOLD, 12),
                Color.WHITE
        ));
        return sp;
    }

    static void styleTextArea(JTextArea ta) {
        ta.setFont(new Font("Consolas", Font.PLAIN, 14));
        ta.setBackground(new Color(25, 35, 65));
        ta.setForeground(Color.WHITE);
        ta.setCaretColor(Color.WHITE);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
    }

    static void styleTextField(JTextField tf) {
        tf.setBackground(new Color(25, 35, 65));
        tf.setForeground(Color.WHITE);
        tf.setCaretColor(Color.WHITE);
        tf.setFont(new Font("Consolas", Font.PLAIN, 14));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 90, 160)),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)
        ));
    }

    static void copyToClipboard(String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new java.awt.datatransfer.StringSelection(text), null);
    }
}