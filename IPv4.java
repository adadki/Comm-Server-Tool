package org.example.TLSTool;

public class IPv4 {
    static boolean isIPv4(String s){
        try{ parseIPv4(s); return true; }catch(Exception e){ return false; }
    }

    static int parseIPv4(String s){
        String[] parts=s.trim().split("\\.");
        if(parts.length!=4) throw new IllegalArgumentException("Invalid IPv4: "+s);
        int out=0;
        for(String p: parts){
            int v=Integer.parseInt(p);
            if(v<0 || v>255) throw new IllegalArgumentException("IPv4 octet out of range: "+p);
            out=(out<<8) | v;
        }
        return out;
    }

    static String toIPv4(int v){
        return ((v>>>24)&0xFF)+"."+((v>>>16)&0xFF)+"."+((v>>>8)&0xFF)+"."+(v&0xFF);
    }

    static int prefixToMask(int prefix){
        if(prefix<0 || prefix>32) throw new IllegalArgumentException("Prefix out of range: "+prefix);
        if(prefix==0) return 0;
        long mask=0xFFFFFFFFL << (32-prefix);
        return (int)mask;
    }

    static Integer extractPrefixFromCidr(String ipCidr){
        int idx=ipCidr.indexOf('/');
        if(idx<0) return null;
        try{ return Integer.parseInt(ipCidr.substring(idx+1)); }catch(Exception e){ return null; }
    }

    static String extractIpFromCidr(String ipCidr){
        int idx=ipCidr.indexOf('/');
        return (idx<0)? ipCidr: ipCidr.substring(0,idx);
    }

    static Subnet calcSubnet(String ipCidr){
        Integer p=extractPrefixFromCidr(ipCidr);
        String ipStr=extractIpFromCidr(ipCidr);
        int ip=parseIPv4(ipStr);
        if(p==null) throw new IllegalArgumentException("Missing prefix in: "+ipCidr);
        int mask=prefixToMask(p);
        int network=ip & mask;
        int broadcast=network | ~mask;
        long hosts=(p==32)?1: (p==31)?2: (1L<<(32-p)) - 2;
        int first=(p<=30)? network+1: ip;
        int last=(p<=30)? broadcast-1: ip;
        return new Subnet(ip,p,mask,network,broadcast,first,last,hosts);
    }

    static boolean ipInSubnet(int ip, Subnet s){
        return (ip & s.mask) == s.network;
    }

    static class Subnet{
        final int ip,prefix,mask,network,broadcast,firstHost,lastHost;
        final long hostCount;
        Subnet(int ip,int prefix,int mask,int network,int broadcast,int firstHost,int lastHost,long hostCount){
            this.ip=ip; this.prefix=prefix; this.mask=mask; this.network=network; this.broadcast=broadcast;
            this.firstHost=firstHost; this.lastHost=lastHost; this.hostCount=hostCount;
        }
    }
}