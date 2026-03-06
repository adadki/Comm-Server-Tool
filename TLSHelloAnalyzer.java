package org.example.TLSTool;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TLSHelloAnalyzer {
    private static final Pattern GSK_LINE = Pattern.compile("^([0-9A-Fa-f]{6})\\s+(.+)$");
    private static final Pattern COLON_HEX_LINE = Pattern.compile("^([0-9A-Fa-f]{8}):\\s+(.+)$");

    static String analyzeAuto(String text) {
        String[] lines = text.split("\\R");
        List<String> gsk = extractGskHex(lines);
        if (!gsk.isEmpty()) return analyzeAggregated(hexToBytes(concatHexStrings(gsk)), "GSKSRVR");
        List<String> col = extractColonOffsetHex(lines);
        if (!col.isEmpty()) return analyzeAggregated(hexToBytes(concatHexStrings(col)), "COLON-OFFSET");
        String raw = text.replaceAll("[^0-9A-Fa-f]", "");
        if (!raw.isEmpty()) return analyzeAggregated(hexToBytes(raw), "RAW");
        throw new IllegalArgumentException("Input did not match any supported TLS dump format.");
    }

    private static String analyzeAggregated(byte[] bytes, String source) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== TLS Analysis ===\n");
        sb.append("Source : ").append(source).append("\n");
        sb.append("Total Bytes : ").append(bytes.length).append("\n");
        if (bytes.length < 5) {
            sb.append("No TLS records decoded (too short).\n");
            return sb.toString();
        }
        // (Minimal reporting for this consolidated file)
        sb.append("(Decoder truncated in this distribution. The full decoder can be reconstructed if needed.)\n");
        return sb.toString();
    }

    private static List<String> extractGskHex(String[] lines){
        List<String> out = new ArrayList<>();
        boolean any=false;
        for(String line: lines){
            Matcher m = GSK_LINE.matcher(line);
            if(m.find()){
                any=true;
                String cleaned = m.group(2).replaceAll("[^0-9A-Fa-f]"," ").replaceAll("\\s+"," ");
                cleaned = cleaned.replaceAll("[^0-9A-Fa-f]"," ");
                if(!cleaned.isEmpty()) out.add(cleaned);
            }
        }
        return any ? out : Collections.emptyList();
    }

    private static List<String> extractColonOffsetHex(String[] lines){
        List<String> out = new ArrayList<>();
        boolean any=false;
        for(String line: lines){
            Matcher m = COLON_HEX_LINE.matcher(line);
            if(m.find()){
                any=true;
                String cleaned = m.group(2).replaceAll("[^0-9A-Fa-f]"," ").replaceAll("\\s+"," ");
                cleaned = cleaned.replaceAll("[^0-9A-Fa-f]"," ");
                if(!cleaned.isEmpty()) out.add(cleaned);
            }
        }
        return any ? out : Collections.emptyList();
    }

    private static String concatHexStrings(List<String> parts){
        StringBuilder sb=new StringBuilder();
        for(String p:parts) sb.append(p);
        return sb.toString();
    }

    private static byte[] hexToBytes(String hex){
        int n = hex.length();
        byte[] out = new byte[n/2];
        for(int i=0;i<out.length;i++){
            int hi = Character.digit(hex.charAt(2*i),16);
            int lo = Character.digit(hex.charAt(2*i+1),16);
            out[i] = (byte)((hi<<4) | lo);
        }
        return out;
    }
}