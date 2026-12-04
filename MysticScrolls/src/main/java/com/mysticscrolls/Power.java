package com.mysticscrolls;

public enum Power {
    NONE(0, "none", "Aucun", true),
    LIGHTNING(1, "lightning", "Foudre", true),
    INFECTION(2, "infection", "Infection", true),
    VOID(3, "void", "Vide", true);

    private final int id;
    private final String key;
    private final String displayName;
    private final boolean implemented;

    Power(int id, String key, String displayName, boolean implemented) {
        this.id = id;
        this.key = key;
        this.displayName = displayName;
        this.implemented = implemented;
    }

    public int getId() { return id; }
    public String getKey() { return key; }
    public String getDisplayName() { return displayName; }
    public boolean isImplemented() { return implemented; }

    public int mask() { return 1 << id; }

    public static Power byId(int id) {
        for (Power p : values()) {
            if (p.id == id) return p;
        }
        return NONE;
    }
}
