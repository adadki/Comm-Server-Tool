package org.example.TLSTool;

class Issue {
    final Severity sev;
    final String message;
    Issue(Severity s,String m){ this.sev=s; this.message=m; }
    public String toString(){ return sev+": "+message; }
}