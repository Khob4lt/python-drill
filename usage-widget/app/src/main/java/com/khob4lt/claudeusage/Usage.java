package com.khob4lt.claudeusage;

/** Utilisation (en %) des fenêtres 5 h et hebdomadaire, avec l'heure de remise à zéro. */
public class Usage {
    public double fiveHour = -1;   // % utilisé, -1 = inconnu
    public long fiveReset = 0;     // epoch ms, 0 = inconnu
    public double week = -1;
    public long weekReset = 0;
    public long fetchedAt = 0;
}
