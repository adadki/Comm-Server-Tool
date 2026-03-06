package org.example.TLSTool;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ProfileParser {
    private static final Pattern LEADING_LINENUM = Pattern.compile("^\\s*\\d+\\s+");
    private static final Pattern WS_MULTISPACE = Pattern.compile("\\s+");
    private static final Pattern MTU_TOKEN = Pattern.compile("(?i)\\bMTU\\s+(\\d{2,5})\\b");

    static ProfileModel parse(String text){
        ProfileModel model = new ProfileModel();
        List<String> lines = new ArrayList<>();
        for(String raw: text.split("\\R")) lines.add(stripLineNum(raw));

        int i=0; boolean inRoutes=false;
        while(i<lines.size()){
            String line = trimRight(lines.get(i));
            String norm = normalizeSpaces(line);
            String upper = norm.toUpperCase(Locale.ROOT).trim();

            if (upper.isEmpty()) { i++; continue; }
            if (upper.startsWith(";")) { i++; continue; } // drop comments completely

            if (upper.startsWith("BEGINROUTES")) { inRoutes=true; addItem(model,line,"BEGINROUTES",null); i++; continue; }
            if (upper.startsWith("ENDROUTES")) { inRoutes=false; addItem(model,line,"ENDROUTES",null); i++; continue; }
            if (inRoutes && upper.startsWith("ROUTE")) { ProfileModel.Route r=parseRoute(norm); r.raw=line; addItem(model,line,"ROUTE",r); model.routes.add(r); i++; continue; }

            if (upper.startsWith("VIPADYNAMIC")) { model.hasVipaDynamicSection=true; addItem(model,line,"VIPADYNAMIC",null); i++; continue; }
            if (upper.startsWith("ENDVIPADYNAMIC")) { addItem(model,line,"ENDVIPADYNAMIC",null); i++; continue; }

            if (upper.startsWith("VIPADEFINE")) { ProfileModel.VipaDefine vd=parseVipaDefine(norm); vd.raw=line; addItem(model,line,"VIPADEFINE",vd); model.vipaDefines.add(vd); i++; continue; }
            if (upper.startsWith("VIPARANGE"))  { ProfileModel.VipaRange vr=parseVipaRange(norm); vr.raw=line; addItem(model,line,"VIPARANGE",vr); model.vipaRanges.add(vr); i++; continue; }

            if (upper.startsWith("INCLUDE ")) { ProfileModel.Inc inc=new ProfileModel.Inc(); inc.target=norm.substring("INCLUDE".length()).trim(); addItem(model,line,"INCLUDE",inc); model.includes.add(inc); i++; continue; }
            if (upper.startsWith("START ")) { String what=norm.substring(5).trim(); addItem(model,line,"START",what); model.starts.add(what); i++; continue; }

            if (upper.startsWith("TCPCONFIG")) { ProfileModel.TcpcfgLine cfg=parseTcpConfig(norm); cfg.raw=line; ProfileModel.SourceItem it=addItem(model,line,"TCPCONFIG",cfg); model.tcpcfg.add(cfg); i++; continue; }
            if (upper.startsWith("IPCONFIG"))  { addItem(model,line,"IPCONFIG",null); i++; continue; }

            if (upper.startsWith("AUTOLOG"))   { addItem(model,line,"AUTOLOG",null); i++; continue; }
            if (upper.startsWith("ENDAUTOLOG")){ addItem(model,line,"ENDAUTOLOG",null); i++; continue; }

            if (upper.startsWith("INTERFACE")){
                int j=i+1;
                List<String> block=new ArrayList<>();
                block.add(line);
                while(j<lines.size()){
                    String nxtRaw = lines.get(j);
                    String nxt = trimRight(nxtRaw);
                    String nxtU = normalizeSpaces(nxt).toUpperCase(Locale.ROOT).trim();

                    if (nxtU.isEmpty()) { block.add(nxt); j++; break; }
                    if (nxtU.startsWith(";")) { j++; continue; }
                    if (isTopLevelStart(nxtU)) break;

                    block.add(nxt); j++;
                }
                ProfileModel.IfDef def = parseInterfaceBlock(block);
                ProfileModel.SourceItem it = addItem(model,line,"INTERFACE",def);
                it.lines.addAll(block);
                model.interfaces.add(def);
                i=j; continue;
            }

            addItem(model,line,"OTHER",null);
            i++;
        }

        if (inRoutes) model.sawBeginRoutesWithoutEnd = true;
        return model;
    }

    private static ProfileModel.SourceItem addItem(ProfileModel m, String line, String kind, Object bound){
        ProfileModel.SourceItem it=new ProfileModel.SourceItem();
        it.kind=kind; it.header=line; it.lines.add(line); it.bound=bound; m.addItem(it); return it;
    }

    private static String stripLineNum(String s){ return LEADING_LINENUM.matcher(s).replaceFirst(""); }
    private static String normalizeSpaces(String s){ return WS_MULTISPACE.matcher(s.trim()).replaceAll(" "); }
    private static String trimRight(String s){ int end=s.length(); while(end>0 && Character.isWhitespace(s.charAt(end-1))) end--; return s.substring(0,end); }
    private static boolean isTopLevelStart(String u){
        return startsWithAny(u, "INCLUDE","AUTOLOG","ENDAUTOLOG","INTERFACE","BEGINROUTES","ENDROUTES","ROUTE","IPCONFIG","VIPADYNAMIC","ENDVIPADYNAMIC","VIPADEFINE","VIPARANGE","START","TCPCONFIG",";");
    }
    private static boolean startsWithAny(String u,String...keys){ for(String k:keys) if(u.startsWith(k)) return true; return false; }

    private static ProfileModel.IfDef parseInterfaceBlock(List<String> block){
        ProfileModel.IfDef def=new ProfileModel.IfDef();
        def.rawLines.addAll(block);

        String first = normalizeSpaces(block.get(0));
        String[] t = first.split("\\s+");
        if(t.length>=2) def.name = t[1];

        for(String raw: block){
            String u = normalizeSpaces(raw).toUpperCase(Locale.ROOT);
            String norm = normalizeSpaces(raw);

            if(u.startsWith("INTERFACE ")) continue;

            String[] parts = norm.split("\\s+");
            for(int k=0;k<parts.length;k++){
                if("PORTNAME".equalsIgnoreCase(parts[k]) && k+1<parts.length){ def.portName=parts[++k]; }
                else if("CHPIDTYPE".equalsIgnoreCase(parts[k]) && k+1<parts.length){ def.chpidType=parts[++k]; }
            }

            if (u.startsWith("DEFINE ")){
                String[] ps = norm.split("\\s+");
                for(int k=1;k<ps.length;k++){
                    String p=ps[k];
                    if(def.type==null){ def.type=p; continue; }
                    if("CHPIDTYPE".equalsIgnoreCase(p) && k+1<ps.length){ def.chpidType=ps[++k]; continue; }
                    if("PORTNAME".equalsIgnoreCase(p) && k+1<ps.length){ def.portName=ps[++k]; continue; }
                }
                Matcher mm = MTU_TOKEN.matcher(norm);
                if(mm.find()) def.mtu=safeParseInt(mm.group(1));
            }
            else if (u.startsWith("IPADDR ")){
                String[] ps=norm.split("\\s+");
                if(ps.length>=2){
                    def.ipCidr=ps[1];
                    for(int k=2;k<ps.length;k++) def.flags.add(ps[k]);
                }
                Matcher mm=MTU_TOKEN.matcher(norm);
                if(mm.find()) def.mtu=safeParseInt(mm.group(1));
            }
            else {
                if(!u.isEmpty() && !u.startsWith(";")){
                    for(int k=0;k<parts.length;k++){
                        String p=parts[k];
                        if(p.equalsIgnoreCase("PORTNAME") || p.equalsIgnoreCase("CHPIDTYPE")){
                            if(k+1<parts.length) k++;
                            continue;
                        }
                        if(!p.isEmpty()) def.flags.add(p);
                    }
                    Matcher mm=MTU_TOKEN.matcher(norm);
                    if(mm.find()) def.mtu=safeParseInt(mm.group(1));
                }
            }
        }
        return def;
    }

    private static ProfileModel.Route parseRoute(String norm){
        String[] p=norm.split("\\s+");
        ProfileModel.Route r=new ProfileModel.Route();

        if(p.length>=2 && "DEFAULT".equalsIgnoreCase(p[1])){
            r.isDefault=true; r.destCidr="DEFAULT";
            if(p.length>=3) r.gateway=p[2];
            if(p.length>=4 && !"MTU".equalsIgnoreCase(p[3])) r.iface=p[3];

            Matcher mm=MTU_TOKEN.matcher(norm);
            if(mm.find()) r.mtu=safeParseInt(mm.group(1));
        } else {
            r.destCidr=(p.length>=2)?p[1]:null;
            r.onLink=false;
            int eq=-1;
            for(int i=0;i<p.length;i++) if("=".equals(p[i])){ eq=i; break; }
            if(eq>=0 && eq+1<p.length){
                r.iface=p[eq+1];
                r.onLink=true;
            }
            Matcher mm=MTU_TOKEN.matcher(norm);
            if(mm.find()) r.mtu=safeParseInt(mm.group(1));
        }
        return r;
    }

    private static ProfileModel.VipaDefine parseVipaDefine(String norm){
        ProfileModel.VipaDefine vd=new ProfileModel.VipaDefine();
        String[] p=norm.split("\\s+");
        for(int i=1;i<p.length;i++){
            String w=p[i];
            if("MOVEABLE".equalsIgnoreCase(w) || "MOVE".equalsIgnoreCase(w)) vd.moveable=true;
            else if("IMMEDIATE".equalsIgnoreCase(w) || "IMMED".equalsIgnoreCase(w)) vd.immediate=true;
            else if(w.contains(".")){
                if(vd.mask==null) vd.mask=w;
                else if(vd.ip==null) vd.ip=w;
            }
        }
        return vd;
    }

    private static ProfileModel.VipaRange parseVipaRange(String norm){
        ProfileModel.VipaRange vr=new ProfileModel.VipaRange();
        String[] p=norm.split("\\s+");
        for(int i=1;i<p.length;i++){
            String w=p[i];
            if("DEFINE".equalsIgnoreCase(w)) vr.define=true;
            else if("MOVEABLE".equalsIgnoreCase(w)) vr.moveable=true;
            else if("NONDISRUPTIVE".equalsIgnoreCase(w)) vr.nondisruptive=true;
            else if(w.contains(".")){
                if(vr.mask==null) vr.mask=w;
                else if(vr.base==null) vr.base=w;
            }
        }
        return vr;
    }

    private static ProfileModel.TcpcfgLine parseTcpConfig(String norm){
        // TCPCONFIG <param> [values] ... [param] [values]
        ProfileModel.TcpcfgLine out=new ProfileModel.TcpcfgLine();
        String rest = norm.substring("TCPCONFIG".length()).trim();
        if (rest.isEmpty()) return out;

        List<String> toks = new ArrayList<>(Arrays.asList(rest.split("\\s+")));
        int i=0;
        while(i<toks.size()){
            String key = toks.get(i).toUpperCase(Locale.ROOT);
            ProfileModel.TcpcfgParam p = new ProfileModel.TcpcfgParam();
            p.keyword = key; p.values = new ArrayList<>();

            // parameters with 2 integers
            if (key.equals("EPHEMERALPORTS")) {
                if (i+2 < toks.size()) { p.values.add(toks.get(++i)); p.values.add(toks.get(++i)); }
            }
            // parameters with 1 integer/number
            else if (oneValueKeywords().contains(key)) {
                if (i+1 < toks.size()) { p.values.add(toks.get(++i)); }
            }
            // parameters with TRUE/FALSE
            else if (key.equals("SENDGARBAGE")) {
                if (i+1 < toks.size()) { p.values.add(toks.get(++i)); }
            }
            // toggles that stand alone: NAGLE/NONAGLE, SELECTIVEACK/NOSELECTIVEACK, RESTRICTLOWPORTS/UNRESTRICTLOWPORTS,
            // DELAYACKS/NODELAYACKS/AUTODELAYACKS, TTLS/NOTTLS, TCPTIMESTAMP/NOTCPTIMESTAMP
            else {
                // keep as-is (no values)
            }

            out.params.add(p);
            i++;
        }
        return out;
    }

    private static Set<String> oneValueKeywords(){
        return new HashSet<>(Arrays.asList(
                "CONNECTINITINTERVAL","CONNECTTIMEOUT","FINWAIT2TIME","FRRTHRESHOLD",
                "INTERVAL","KEEPALIVEPROBEINTERVAL","KEEPALIVEPROBES","MAXIMUMRETRANSMITTIME",
                "QUEUEDRTT","RETRANSMITATTEMPTS","TCPMAXRCVBUFRSIZE","TCPMAXSENDBUFRSIZE",
                "TCPRCVBUFRSIZE","TCPSENDBUFRSIZE","TIMEWAITINTERVAL"
        ));
    }

    private static Integer safeParseInt(String s){
        try{ return Integer.parseInt(s.replaceAll("[Kk]$","000")); }
        catch(Exception e){ return null; }
    }
}