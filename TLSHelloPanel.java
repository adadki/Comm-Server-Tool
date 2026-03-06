package org.example.TLSTool;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class TLSHelloPanel extends JPanel {
    private final JTextArea input1 = new JTextArea(16, 90);
    private final JTextArea output = new JTextArea(22, 90);

    public TLSHelloPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        TLSTool.styleTextArea(input1);
        top.add(TLSTool.titled(input1, "Input (GSKSRVR offset format OR raw hex)"), BorderLayout.CENTER);

        TLSTool.styleTextArea(output);
        output.setEditable(false);
        JScrollPane outScroll = TLSTool.titled(output, "Analysis Output (diagnostic)");

        JButton analyzeBtn = new JButton("Analyze TLS");
        JButton copyBtn = new JButton("Copy Output");
        JButton resetBtn = new JButton("Reset");

        analyzeBtn.addActionListener(e -> analyze());
        copyBtn.addActionListener(e -> TLSTool.copyToClipboard(output.getText()));
        resetBtn.addActionListener(e -> { input1.setText(""); output.setText(""); });

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnPanel.add(analyzeBtn); btnPanel.add(copyBtn); btnPanel.add(resetBtn);

        add(top, BorderLayout.NORTH);
        add(outScroll, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private void analyze() {
        String combined = input1.getText().trim();
        if (combined.isEmpty()) { output.setText("No input provided."); return; }
        try {
            String analysis = TLSHelloAnalyzer.analyzeAuto(combined);
            output.setText(analysis);
        } catch (Exception ex) {
            output.setText("Parsing error: " + ex.getMessage());
        }
    }
}