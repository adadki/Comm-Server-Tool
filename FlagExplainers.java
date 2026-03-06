package org.example.TLSTool;

import java.util.*;

public class FlagExplainers {
    private static final Map<String,String> MEANINGS=new HashMap<>();
    static {
        MEANINGS.put("NONROUTER","This interface will not forward packets for other networks (no IP routing).");
        MEANINGS.put("PRIROUTER","Marks this interface as a primary router (site-specific usage).");
    }

    static List<String> explainFlags(Collection<String> flags){
        if(flags==null || flags.isEmpty()) return Collections.emptyList();
        List<String> out=new ArrayList<>();
        List<String> unknown=new ArrayList<>();
        for(String f: flags){
            String key=f.toUpperCase(Locale.ROOT);
            String m=MEANINGS.get(key);
            if(m!=null) out.add(key+": "+m);
            else unknown.add(f);
        }
        if(!unknown.isEmpty()) out.add("Other flags: "+String.join(" ",unknown)+" (tuning/implementation-specific).");
        return out;
    }
}