package ui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;

public final class Theme {
    private Theme() {}

    public static final Color BACKGROUND = new Color(241, 245, 249);
    public static final Color SURFACE = new Color(255, 255, 255);
    public static final Color SURFACE_ALT = new Color(247, 249, 252);
    public static final Color PRIMARY = new Color(75, 101, 132);
    public static final Color PRIMARY_DARK = new Color(51, 73, 101);
    public static final Color PRIMARY_LIGHT = new Color(222, 231, 241);
    public static final Color TEXT = new Color(42, 54, 69);
    public static final Color TEXT_MUTED = new Color(112, 126, 143);
    public static final Color BORDER = new Color(220, 227, 235);
    public static final Color SUCCESS = new Color(65, 125, 112);
    public static final Color DANGER = new Color(174, 83, 88);
    public static final Color WHITE = Color.WHITE;

    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_MEDIUM = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 23);
    public static final Font FONT_SALDO = new Font("Segoe UI", Font.BOLD, 17);

    public static final Border FIELD_BORDER = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(7, 9, 7, 9));
    public static final Border PANEL_BORDER = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(14, 16, 14, 16));

    public static void apply() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageFont", FONT);
        UIManager.put("Button.font", FONT_MEDIUM);
        UIManager.put("Label.font", FONT);
        UIManager.put("TextField.font", FONT);
        UIManager.put("ComboBox.font", FONT);
        UIManager.put("Table.font", FONT);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", PRIMARY_LIGHT);
        UIManager.put("Table.selectionForeground", PRIMARY_DARK);
    }

    public static void styleField(JTextField field) {
        field.setFont(FONT);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(PRIMARY_DARK);
        field.setBorder(FIELD_BORDER);
        field.setPreferredSize(new java.awt.Dimension(field.getPreferredSize().width, 36));
    }

    public static void styleCombo(JComboBox<?> combo) {
        combo.setFont(FONT);
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER));
        combo.setPreferredSize(new java.awt.Dimension(150, 36));
    }

    public static void styleButton(JButton button, Color background, Color foreground) {
        button.setFont(FONT_MEDIUM);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.darker(), 1),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT);
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(PRIMARY_DARK);
        table.setGridColor(BORDER);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(FONT_MEDIUM);
        table.getTableHeader().setForeground(PRIMARY_DARK);
        table.getTableHeader().setBackground(PRIMARY_LIGHT);
        table.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 38));
        table.getTableHeader().setReorderingAllowed(false);
    }
}
