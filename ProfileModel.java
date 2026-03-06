package org.example.TLSTool;

import java.util.*;

public class ProfileModel {
    final List<SourceItem> items = new ArrayList<>();
    final List<Inc> includes = new ArrayList<>();
    final List<IfDef> interfaces = new ArrayList<>();
    final List<Route> routes = new ArrayList<>();
    final List<VipaDefine> vipaDefines = new ArrayList<>();
    final List<VipaRange> vipaRanges = new ArrayList<>();
    final List<TcpcfgLine> tcpcfg = new ArrayList<>();
    final List<String> starts = new ArrayList<>();
    boolean hasVipaDynamicSection = false;
    boolean sawBeginRoutesWithoutEnd = false;

    void addItem(SourceItem it){ items.add(it); }

    static class Inc { String target; }
    static class IfDef { String name; String type; String chpidType; String portName; String ipCidr; Integer mtu; List<String> flags=new ArrayList<>(); List<String> rawLines=new ArrayList<>(); }
    static class Route { boolean isDefault; String destCidr; String gateway; String iface; Integer mtu; String raw; boolean onLink; }
    static class VipaDefine { boolean moveable; boolean immediate; String mask; String ip; String raw; }
    static class VipaRange { boolean define; boolean moveable; boolean nondisruptive; String mask; String base; String raw; }

    static class TcpcfgLine {
        String raw;
        List<TcpcfgParam> params = new ArrayList<>();
    }
    static class TcpcfgParam {
        String keyword;            // e.g., EPHEMERALPORTS, TTLS, RESTRICTLOWPORTS, CONNECTTIMEOUT
        List<String> values;       // e.g., ["1024","65535"], or ["75"], or ["TRUE"]
    }

    static class SourceItem { String header; List<String> lines=new ArrayList<>(); String kind; Object bound; }
}
