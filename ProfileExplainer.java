package org.example.TLSTool;

import java.util.*;

public class ProfileExplainer {

    static String explain(ProfileModel m){
        StringBuilder out=new StringBuilder(20000);
        List<Issue> issues=new ArrayList<>();

        for(ProfileModel.SourceItem it: m.items){
            if(it.kind.equals("COMMENT")) continue;
            for(String ln: it.lines) if(ln!=null) out.append(ln).append("\n");

            switch(it.kind){
                case "INCLUDE": {
                    ProfileModel.Inc inc=(ProfileModel.Inc) it.bound;
                    out.append(" -> Includes additional profile statements from ").append(inc.target).append(". Anything defined there (interfaces, routes, VIPAs) becomes part of this stack's config at startup.\n");
                    break;
                }
                case "AUTOLOG": out.append(" -> AUTOLOG section begins. Components listed here auto-start with the stack.\n"); break;
                case "ENDAUTOLOG": out.append(" -> End of AUTOLOG section.\n"); break;

                case "INTERFACE": {
                    ProfileModel.IfDef d=(ProfileModel.IfDef) it.bound;
                    out.append(" -> Defines an IP interface named ").append(safe(d.name)).append(". ");
                    if(d.type!=null) out.append("Type ").append(d.type).append(". ");
                    if(d.chpidType!=null) out.append("CHPIDTYPE ").append(d.chpidType).append(". ");
                    if(d.portName!=null) out.append("PORTNAME ").append(d.portName).append(".\n");

                    if(d.ipCidr!=null){
                        try{
                            IPv4.Subnet s=IPv4.calcSubnet(d.ipCidr);
                            out.append(" Subnet: Mask ").append(IPv4.toIPv4(s.mask)).append(" (/").append(s.prefix).append("); Network ").append(IPv4.toIPv4(s.network)).append("; Broadcast ").append(IPv4.toIPv4(s.broadcast)).append("; ");
                            if(s.prefix<=30) out.append("Usable range ").append(IPv4.toIPv4(s.firstHost)).append(" – ").append(IPv4.toIPv4(s.lastHost)).append(" ("+s.hostCount+" hosts).\n");
                            else if(s.prefix==31) out.append("/31 point‑to‑point.\n");
                            else out.append("/32 single host.\n");
                        }catch(Exception e){
                            issues.add(new Issue(Severity.CRITICAL,"Invalid IPADDR on interface "+safe(d.name)+": "+d.ipCidr));
                        }
                    } else {
                        out.append(" No IPADDR found here.\n");
                        issues.add(new Issue(Severity.WARNING,"Interface "+safe(d.name)+" has no IPADDR in the snippet."));
                    }
                    if(d.mtu!=null){ out.append(" MTU ").append(d.mtu).append(".\n"); }
                    break;
                }

                case "BEGINROUTES": out.append(" -> Start of the static routes.\n"); break;
                case "ROUTE": {
                    ProfileModel.Route r=(ProfileModel.Route) it.bound;
                    if(r.isDefault){
                        out.append(" -> Default route: ").append(safe(r.gateway));
                        if(r.iface!=null) out.append(" via ").append(r.iface);
                        if(r.mtu!=null) out.append(" (MTU ").append(r.mtu).append(")");
                        out.append("\n");
                    } else {
                        if(r.onLink) out.append(" -> On‑link route to ").append(safe(r.destCidr)).append(" on ").append(safe(r.iface)).append("\n");
                        else out.append(" -> Specific route to ").append(safe(r.destCidr)).append("\n");
                        if(r.mtu!=null) out.append(" MTU ").append(r.mtu).append("\n");
                    }
                    break;
                }
                case "ENDROUTES": out.append(" -> End of static routes.\n"); break;
                case "IPCONFIG": out.append(" -> Global IPv4 settings marker (sub-options not shown here).\n"); break;

                case "VIPADYNAMIC": out.append(" -> Begin VIPADYNAMIC (virtual IPs, HA).\n"); break;
                case "VIPADEFINE": {
                    ProfileModel.VipaDefine vd=(ProfileModel.VipaDefine) it.bound;
                    out.append(" -> VIPA definition. ");
                    if(vd.ip!=null) out.append(vd.ip).append(" ");
                    if(vd.mask!=null) out.append("/").append(maskToPrefixSafe(vd.mask));
                    if(vd.moveable) out.append(" MOVEABLE");
                    if(vd.immediate) out.append(" IMMEDIATE");
                    out.append("\n");
                    break;
                }
                case "VIPARANGE": out.append(" -> VIPA range definition.\n"); break;
                case "ENDVIPADYNAMIC": out.append(" -> End of VIPADYNAMIC section.\n"); break;

                case "START": {
                    String what=(String) it.bound;
                    out.append(" -> Bring online: ").append(what).append(".\n");
                    break;
                }

                case "TCPCONFIG": {
                    ProfileModel.TcpcfgLine cfg=(ProfileModel.TcpcfgLine) it.bound;
                    explainTcpcfg(out, cfg, issues);
                    break;
                }

                default: out.append(" -> Not parsed here; shown for completeness.\n");
            }
            out.append("\n");
        }

        // ---- Summary ----
        out.append("---- Summary ----\n");
        if(!m.interfaces.isEmpty()){
            out.append("Interfaces:\n");
            for(ProfileModel.IfDef d: m.interfaces){
                out.append(" • ").append(safe(d.name));
                if(d.type!=null) out.append(" [").append(d.type).append("]");
                if(d.portName!=null) out.append(" (PORTNAME ").append(d.portName).append(")");
                if(d.chpidType!=null) out.append(" [CHPIDTYPE ").append(d.chpidType).append("]");
                if(d.ipCidr!=null) out.append(" owns ").append(d.ipCidr);
                if(d.mtu!=null) out.append(" MTU ").append(d.mtu);
                out.append("\n");
            }
        }

        if(!m.routes.isEmpty()){
            out.append("Routes:\n");
            for(ProfileModel.Route r: m.routes){
                if(r.isDefault){
                    out.append(" • default -> ").append(safe(r.gateway));
                    if(r.iface!=null) out.append(" on ").append(r.iface);
                    if(r.mtu!=null) out.append(" (MTU ").append(r.mtu).append(")");
                } else {
                    out.append(" • ").append(safe(r.destCidr));
                    if(r.onLink && r.iface!=null) out.append(" on-link via ").append(r.iface);
                    if(!r.onLink && r.iface!=null) out.append(" via ").append(r.iface);
                    if(r.mtu!=null) out.append(" (MTU ").append(r.mtu).append(")");
                }
                out.append("\n");
            }
        }

        if(!m.tcpcfg.isEmpty()){
            out.append("TCP Config:\n");
            for(ProfileModel.TcpcfgLine l: m.tcpcfg){
                out.append(" • ");
                for(int i=0;i<l.params.size();i++){
                    ProfileModel.TcpcfgParam p=l.params.get(i);
                    out.append(p.keyword);
                    if(p.values!=null && !p.values.isEmpty()) out.append(" ").append(String.join(" ",p.values));
                    if(i<l.params.size()-1) out.append("; ");
                }
                out.append("\n");
            }
        }

        if(!m.includes.isEmpty()){
            out.append("Includes:\n");
            for(ProfileModel.Inc inc: m.includes) out.append(" • ").append(inc.target).append("\n");
        }
        if(!m.starts.isEmpty()){
            out.append("Start directives:\n");
            for(String s: m.starts) out.append(" • ").append(s).append("\n");
        }

        analyzeForIssues(m, issues);

        out.append("\n---- Issues Detected ----\n");
        if(issues.isEmpty()) out.append("No issues detected.\n");
        else {
            issues.sort((a,b)->{
                int ra=rank(a.sev), rb=rank(b.sev); return Integer.compare(ra, rb);
            });
            for(Issue is: issues) out.append("• ").append(is.toString()).append("\n");
        }
        return out.toString();
    }

    private static void explainTcpcfg(StringBuilder out, ProfileModel.TcpcfgLine cfg, List<Issue> issues){
        out.append(" -> TCPCONFIG parameters:\n");
        for (ProfileModel.TcpcfgParam p : cfg.params) {
            String k = p.keyword.toUpperCase(Locale.ROOT);
            List<String> v = (p.values==null)? Collections.emptyList(): p.values;

            switch(k){
                case "TTLS": out.append(" TTLS: Enables AT‑TLS in the TCP/IP stack (policies controlled by PAGENT).\n"); break;
                case "NOTTLS": out.append(" NOTTLS: Disables AT‑TLS in the stack.\n"); break;

                case "EPHEMERALPORTS":
                    if (v.size()>=2) {
                        Integer lo = safeInt(v.get(0)); Integer hi = safeInt(v.get(1));
                        out.append(" EPHEMERALPORTS: TCP client ephemeral range ").append(v.get(0)).append("–").append(v.get(1)).append(".\n");
                        if (lo==null || hi==null) issues.add(new Issue(Severity.CRITICAL, "EPHEMERALPORTS not numeric."));
                        else {
                            if (lo>hi) issues.add(new Issue(Severity.CRITICAL, "EPHEMERALPORTS start "+lo+" > end "+hi));
                            if (lo<1024 || hi>65535) issues.add(new Issue(Severity.WARNING, "EPHEMERALPORTS outside 1024–65535."));
                            if (hi-lo+1 < 256) issues.add(new Issue(Severity.INFO, "Ephemeral range very small; risk of port exhaustion."));
                        }
                    } else out.append(" EPHEMERALPORTS: (missing values)\n");
                    break;

                case "RESTRICTLOWPORTS": out.append(" RESTRICTLOWPORTS: Restricts bind to ports <1024 unless authorized.\n"); break;
                case "UNRESTRICTLOWPORTS":
                    out.append(" UNRESTRICTLOWPORTS: Allows bind to ports <1024 without special authority (not recommended).\n");
                    issues.add(new Issue(Severity.WARNING, "UNRESTRICTLOWPORTS reduces protection for well‑known ports."));
                    break;

                case "DELAYACKS": out.append(" DELAYACKS: Delay TCP ACK when PUSH flag is set (default behavior).\n"); break;
                case "NODELAYACKS": out.append(" NODELAYACKS: Send TCP ACK immediately for segments with PUSH flag.\n"); break;
                case "AUTODELAYACKS": out.append(" AUTODELAYACKS: Autonomically decide delayed vs immediate ACK.\n"); break;

                case "NAGLE": out.append(" NAGLE: Enable Nagle algorithm (coalesce small sends).\n"); break;
                case "NONAGLE": out.append(" NONAGLE: Disable Nagle (lower latency; more segments).\n"); break;

                case "SELECTIVEACK": out.append(" SELECTIVEACK: Enable TCP SACK.\n"); break;
                case "NOSELECTIVEACK":
                    out.append(" NOSELECTIVEACK: Disable TCP SACK.\n");
                    issues.add(new Issue(Severity.INFO, "NOSELECTIVEACK can reduce loss recovery efficiency."));
                    break;

                case "TCPTIMESTAMP": out.append(" TCPTIMESTAMP: Enable TCP timestamps option.\n"); break;
                case "NOTCPtimestamp":
                case "NOTCPTIMESTAMP": out.append(" NOTCPTIMESTAMP: Disable TCP timestamps option.\n"); break;

                case "SENDGARBAGE":
                    if (!v.isEmpty()) out.append(" SENDGARBAGE: ").append(v.get(0)).append(" (send 1 byte on FIN to flush apps expecting data).\n");
                    else out.append(" SENDGARBAGE: (missing TRUE/FALSE)\n");
                    break;

                case "CONNECTTIMEOUT":
                    emitOne("CONNECTTIMEOUT", v, "seconds", out);
                    Integer cto = firstInt(v);
                    if (cto!=null && (cto<5 || cto>190)) issues.add(new Issue(Severity.INFO, "CONNECTTIMEOUT is outside 5–190 typical range."));
                    break;

                case "CONNECTINITINTERVAL":
                    emitOne("CONNECTINITINTERVAL", v, "ms", out);
                    Integer cii = firstInt(v);
                    if (cii!=null && (cii<100 || cii>3000)) issues.add(new Issue(Severity.INFO, "CONNECTINITINTERVAL outside 100–3000 ms typical range."));
                    break;

                case "MAXIMUMRETRANSMITTIME": emitOne("MAXIMUMRETRANSMITTIME", v, "seconds", out); break;
                case "RETRANSMITATTEMPTS": emitOne("RETRANSMITATTEMPTS", v, null, out); break;
                case "FRRTHRESHOLD": emitOne("FRRTHRESHOLD", v, "ACKs", out); break;
                case "KEEPALIVEPROBES": emitOne("KEEPALIVEPROBES", v, null, out); break;
                case "KEEPALIVEPROBEINTERVAL": emitOne("KEEPALIVEPROBEINTERVAL", v, "seconds", out); break;
                case "INTERVAL": emitOne("INTERVAL (default keepalive)", v, "minutes", out); break;
                case "FINWAIT2TIME": emitOne("FINWAIT2TIME", v, "seconds", out); break;
                case "TIMEWAITINTERVAL": emitOne("TIMEWAITINTERVAL", v, "seconds", out); break;
                case "QUEUEDRTT": emitOne("QUEUEDRTT", v, "ms", out); break;
                case "TCPMAXRCVBUFRSIZE": emitOne("TCPMAXRCVBUFRSIZE", v, "bytes", out); break;
                case "TCPMAXSENDBUFRSIZE": emitOne("TCPMAXSENDBUFRSIZE", v, "bytes", out); break;
                case "TCPRCVBUFRSIZE": emitOne("TCPRCVBUFRSIZE", v, "bytes", out); break;
                case "TCPSENDBUFRSIZE": emitOne("TCPSENDBUFRSIZE", v, "bytes", out); break;

                default:
                    out.append(" ").append(k);
                    if (!v.isEmpty()) out.append(" ").append(String.join(" ", v));
                    out.append(" (unrecognized/less common parameter in this build).\n");
            }
        }
    }

    private static void emitOne(String name, List<String> v, String unit, StringBuilder out){
        if (v.isEmpty()) { out.append(" ").append(name).append(": (missing value)\n"); return; }
        String val=v.get(0);
        if (unit!=null) out.append(" ").append(name).append(": ").append(val).append(" ").append(unit).append(".\n");
        else out.append(" ").append(name).append(": ").append(val).append(".\n");
    }

    private static Integer firstInt(List<String> v){
        if(v.isEmpty()) return null;
        try{ return Integer.parseInt(v.get(0).replaceAll("[Kk]$","000")); }
        catch(Exception e){ return null; }
    }

    private static Integer maskToPrefixSafe(String dotted){
        try{
            String[] p=dotted.trim().split("\\.");
            if(p.length!=4) return -1;
            int mask=0;
            for(String s: p){ int v=Integer.parseInt(s); mask=(mask<<8) | (v&0xFF); }
            int cnt=0; boolean zero=false;
            for(int i=31;i>=0;i--){
                boolean bit=((mask>>>i)&1)==1;
                if(bit){
                    if(zero) return -1;
                    cnt++;
                } else zero=true;
            }
            return cnt;
        }catch(Exception e){ return -1; }
    }

    private static String safe(String s){ return (s==null?"?":s); }

    private static int rank(Severity s){
        switch(s){ case CRITICAL:return 0; case WARNING:return 1; default:return 2; }
    }

    private static void analyzeForIssues(ProfileModel m, List<Issue> issues){
        Map<String, IPv4.Subnet> ifaceSubnet=new HashMap<>();
        Map<String,Integer> ifaceMtu=new HashMap<>();
        Map<String,Integer> ifaceIp=new HashMap<>();

        for(ProfileModel.IfDef d: m.interfaces){
            if(d.ipCidr!=null){
                try{ IPv4.Subnet s=IPv4.calcSubnet(d.ipCidr); ifaceSubnet.put(d.name,s); ifaceIp.put(d.name,s.ip);}
                catch(Exception e){ issues.add(new Issue(Severity.CRITICAL, "Interface "+safe(d.name)+" has invalid IPADDR: "+d.ipCidr)); }
            }
            if(d.mtu!=null) ifaceMtu.put(d.name,d.mtu);
        }

        List<ProfileModel.IfDef> ifs=m.interfaces;
        for(int i=0;i<ifs.size();i++){
            ProfileModel.IfDef a=ifs.get(i);
            for(int j=i+1;j<ifs.size();j++){
                ProfileModel.IfDef b=ifs.get(j);
                IPv4.Subnet sa=ifaceSubnet.get(a.name);
                IPv4.Subnet sb=ifaceSubnet.get(b.name);
                if(sa!=null && sb!=null){
                    boolean overlap = !(sa.broadcast < sb.network || sb.broadcast < sa.network);
                    if(overlap) issues.add(new Issue(Severity.WARNING, "Interfaces "+a.name+" and "+b.name+" appear to have overlapping subnets."));
                }
                Integer ipa=ifaceIp.get(a.name), ipb=ifaceIp.get(b.name);
                if(ipa!=null && ipb!=null && ipa.equals(ipb)) issues.add(new Issue(Severity.CRITICAL, "Duplicate IP address on interfaces "+a.name+" and "+b.name+"."));
            }
        }

        long defaultCount=m.routes.stream().filter(r->r.isDefault).count();
        if(defaultCount==0) issues.add(new Issue(Severity.CRITICAL, "Default route is missing."));
        if(defaultCount>1) issues.add(new Issue(Severity.WARNING, "Multiple default routes detected ("+defaultCount+")."));

        for(ProfileModel.Route r: m.routes){
            if(r.isDefault){
                if(r.gateway!=null && IPv4.isIPv4(r.gateway)){
                    int gw=IPv4.parseIPv4(r.gateway);
                    boolean reachable=false; String via=null;
                    for(Map.Entry<String,IPv4.Subnet> e: ifaceSubnet.entrySet()){
                        if(IPv4.ipInSubnet(gw,e.getValue())){ reachable=true; via=e.getKey(); break; }
                    }
                    if(!reachable) issues.add(new Issue(Severity.CRITICAL, "Default gateway "+r.gateway+" is not in any local interface subnet."));
                    else if(r.iface!=null && !r.iface.equalsIgnoreCase(via)){
                        IPv4.Subnet s=ifaceSubnet.get(r.iface);
                        if(s!=null && !IPv4.ipInSubnet(gw,s)) issues.add(new Issue(Severity.CRITICAL, "Default route pins interface "+r.iface+" but gateway "+r.gateway+" is not in that interface’s subnet."));
                    }
                } else issues.add(new Issue(Severity.CRITICAL, "Default route has no valid gateway IP."));
            }
            else {
                if(r.onLink && r.iface!=null && r.destCidr!=null){
                    IPv4.Subnet boundIfaceSubnet=ifaceSubnet.get(r.iface);
                    try{
                        IPv4.Subnet ds=IPv4.calcSubnet(r.destCidr);
                        boolean same=(boundIfaceSubnet!=null)&&(boundIfaceSubnet.network==ds.network)&&(boundIfaceSubnet.prefix==ds.prefix);
                        if(!same && boundIfaceSubnet!=null) issues.add(new Issue(Severity.WARNING, "On‑link route "+r.destCidr+" bound to "+r.iface+" does not match the interface’s subnet."));
                    }catch(Exception e){
                        issues.add(new Issue(Severity.CRITICAL, "Invalid route destination: "+r.destCidr));
                    }
                }
            }
            if(r.mtu!=null && r.iface!=null){
                Integer imtu=ifaceMtu.get(r.iface);
                if(imtu!=null && r.mtu<imtu) issues.add(new Issue(Severity.WARNING, "Route MTU "+r.mtu+" on "+r.iface+" is lower than the interface MTU "+imtu+"."));
                if(r.mtu==1492) issues.add(new Issue(Severity.INFO, "Route MTU 1492 is typical for PPPoE; verify path on Ethernet."));
            }
        }

        if(m.sawBeginRoutesWithoutEnd) issues.add(new Issue(Severity.WARNING, "BEGINROUTES without ENDROUTES."));
        if(m.interfaces.isEmpty()) issues.add(new Issue(Severity.INFO, "No interfaces in the snippet."));
        if(m.starts.isEmpty()) issues.add(new Issue(Severity.INFO, "No START statements found."));
    }

    private static Integer safeInt(String s){
        try{ return Integer.parseInt(s.replaceAll("[Kk]$","000")); }
        catch(Exception e){ return null; }
    }
}