package com.createplus.infinity;

public enum StoneType {
    SPACE(
        "space",
        "Joia do Espaço",
        0x3B9EFF,
        0.23f, 0.62f, 1.0f,
        24,
        "Clique Direito: Portal Espacial (40m) | Shift+Dir: Âncora Espacial"
    ),
    POWER(
        "power",
        "Joia do Poder",
        0xC040FF,
        0.75f, 0.25f, 1.0f,
        30,
        "Clique Direito: Feixe Cósmico + Onda de Choque | Passivo: Força II & Haste II"
    ),
    TIME(
        "time",
        "Joia do Tempo",
        0x2EE878,
        0.18f, 0.91f, 0.47f,
        50,
        "Clique Direito: Cúpula Temporal (congela mobs/projéteis) | Shift+Dir: Rebobinar 5s"
    ),
    REALITY(
        "reality",
        "Joia da Realidade",
        0xFF334B,
        1.0f, 0.20f, 0.29f,
        40,
        "Clique Direito: Distorção Rubi (dissolve projéteis, escudo e cura)"
    ),
    SOUL(
        "soul",
        "Joia da Alma",
        0xFF9626,
        1.0f, 0.59f, 0.15f,
        45,
        "Clique Direito: Dreno de Almas | Passivo: Ressurreição automática (60s)"
    ),
    MIND(
        "mind",
        "Joia da Mente",
        0xFFE438,
        1.0f, 0.89f, 0.22f,
        30,
        "Clique Direito: Telecinese + Controle Mental (mobs lutam entre si)"
    ),
    SNAP(
        "snap",
        "ESTALO DO INFINITO",
        0xFFF2B2,
        1.0f, 0.95f, 0.72f,
        120,
        "Clique Direito: Desintegra metade dos inimigos (40m) em cinzas + cura total"
    );

    public final String id;
    public final String displayName;
    public final int colorRgb;
    public final float r;
    public final float g;
    public final float b;
    public final int cooldownTicks;
    public final String description;

    StoneType(String id, String displayName, int colorRgb, float r, float g, float b, int cooldownTicks, String description) {
        this.id = id;
        this.displayName = displayName;
        this.colorRgb = colorRgb;
        this.r = r;
        this.g = g;
        this.b = b;
        this.cooldownTicks = cooldownTicks;
        this.description = description;
    }

    public static StoneType byOrdinal(int ordinal) {
        StoneType[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    public StoneType next(int delta) {
        return byOrdinal(this.ordinal() + delta);
    }
}
