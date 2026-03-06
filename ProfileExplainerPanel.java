package org.example.TLSTool;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ProfileExplainerPanel extends JPanel {
    private final JTextArea input = new JTextArea(18, 90);
    private final JTextArea output = new JTextArea(22, 90);

    public ProfileExplainerPanel() {
        setLayout(new BorderLayout(10,10));
        setBorder(new EmptyBorder(12,12,12,12));

        JPanel top = new JPanel(new BorderLayout(8,8));
        TLSTool.styleTextArea(input);
        top.add(TLSTool.titled(input, "Paste z/OS TCP/IP PROFILE (comments ';' ignored)"), BorderLayout.CENTER);

        TLSTool.styleTextArea(output);
        output.setEditable(false);
        JScrollPane outScroll = TLSTool.titled(output, "Read‑out • Summary • Issues");

        JButton explainBtn = new JButton("Explain");
        JButton copyBtn = new JButton("Copy Output");
        JButton resetBtn = new JButton("Reset");
        explainBtn.addActionListener(e -> explain());
        copyBtn.addActionListener(e -> TLSTool.copyToClipboard(output.getText()));
        resetBtn.addActionListener(e -> { input.setText(""); output.setText(""); });

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));
        btnPanel.add(explainBtn); btnPanel.add(copyBtn); btnPanel.add(resetBtn);

        add(top,BorderLayout.NORTH);
        add(outScroll,BorderLayout.CENTER);
        add(btnPanel,BorderLayout.SOUTH);
    }

    private void explain(){
        String txt = input.getText();
        if(txt.trim().isEmpty()){ output.setText("No input provided."); return; }
        try{
            ProfileModel m = ProfileParser.parse(txt);
            String rendered = ProfileExplainer.explain(m);
            output.setText(rendered);
        } catch(Exception ex){
            output.setText("Parse error: "+ex.getMessage());
        }
    }
}