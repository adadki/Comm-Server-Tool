package org.example.TLSTool;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class CidrPanel extends JPanel {
    private final JTextField ipField = new JTextField("192.168.1.10");
    private final JTextField prefixOrMaskField = new JTextField("/24");
    private final JTextArea output = new JTextArea(14, 90);

    public CidrPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel inputs = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6,6,6,6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridy = 0;
        JLabel ipLabel = new JLabel("IP address (IPv4):");
        gc.gridx = 0; inputs.add(ipLabel, gc);
        TLSTool.styleTextField(ipField);
        gc.gridx = 1; inputs.add(ipField, gc);

        gc.gridy++;
        JLabel pmLabel = new JLabel("Prefix or Mask:");
        gc.gridx = 0; inputs.add(pmLabel, gc);
        TLSTool.styleTextField(prefixOrMaskField);
        gc.gridx = 1; inputs.add(prefixOrMaskField, gc);

        JButton calcBtn = new JButton("Calculate");
        JButton copyBtn = new JButton("Copy Result");
        calcBtn.addActionListener(e -> calculate());
        copyBtn.addActionListener(e -> TLSTool.copyToClipboard(output.getText()));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));
        btns.add(calcBtn); btns.add(copyBtn);
        gc.gridy++; gc.gridx=1; inputs.add(btns, gc);

        TLSTool.styleTextArea(output);
        output.setEditable(false);
        JScrollPane scroll = TLSTool.titled(output, "Results");

        add(inputs, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private void calculate(){
        try{
            String ipStr = ipField.getText().trim();
            String pm = prefixOrMaskField.getText().trim();

            int ip = parseIPv4(ipStr);
            int prefix = parsePrefix(pm);
            if(prefix < 0 || prefix > 32){ output.setText("Error: Prefix must be 0–32."); return; }

            int mask = prefixToMask(prefix);
            int network = ip & mask;
            int broadcast = network | ~mask;

            long hosts;
            if(prefix==32) hosts=1;
            else if(prefix==31) hosts=2;
            else hosts=(1L<<(32-prefix))-2;

            StringBuilder sb=new StringBuilder();
            sb.append("Input\n IP: ").append(intToIPv4(ip)).append("\n Prefix: /").append(prefix).append("\n\n");
            sb.append("Results\n Netmask: ").append(intToIPv4(mask)).append("\n Network: ").append(intToIPv4(network)).append("\n Broadcast: ").append(intToIPv4(broadcast)).append("\n");
            if(prefix<=30){
                sb.append(" First Host: ").append(intToIPv4(network+1)).append("\n Last Host: ").append(intToIPv4(broadcast-1)).append("\n Host Count: ").append(hosts).append("\n");
            } else if(prefix==31){
                sb.append(" /31 is point-to-point (2 addresses, no network/broadcast semantics).\n");
            } else {
                sb.append(" /32 is a single host address.\n");
            }
            output.setText(sb.toString());
        } catch(Exception ex){
            output.setText("Error: " + ex.getMessage());
        }
    }

    private static int parsePrefix(String pm){
        if(pm.startsWith("/")) pm = pm.substring(1);
        if(pm.contains(".")){
            int mask = parseIPv4(pm);
            return maskToPrefix(mask);
        }
        return Integer.parseInt(pm);
    }

    private static int parseIPv4(String s){
        String[] parts = s.split("\\.");
        if(parts.length!=4) throw new IllegalArgumentException("Invalid IPv4: "+s);
        int out=0;
        for(String p:parts){
            int v=Integer.parseInt(p);
            if(v<0 || v>255) throw new IllegalArgumentException("IPv4 octet out of range: "+p);
            out=(out<<8) | v;
        }
        return out;
    }

    private static String intToIPv4(int v){
        return ((v>>>24)&0xFF)+"."+((v>>>16)&0xFF)+"."+((v>>>8)&0xFF)+"."+(v&0xFF);
    }

    private static int prefixToMask(int prefix){
        if(prefix==0) return 0;
        long mask=0xFFFFFFFFL << (32-prefix);
        return (int)mask;
    }

    private static int maskToPrefix(int mask){
        long m = mask & 0xFFFFFFFFL;
        boolean seenZero=false;
        int count=0;
        for(int i=31;i>=0;i--){
            boolean bit=((m>>>i)&1L)==1L;
            if(bit){
                if(seenZero) throw new IllegalArgumentException("Netmask not contiguous.");
                count++;
            } else {
                seenZero=true;
            }
        }
        return count;
    }
}