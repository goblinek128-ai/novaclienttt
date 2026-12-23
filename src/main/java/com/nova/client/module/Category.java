package com.nova.client.module;

public enum Category {
    COMBAT("Combat"), NETWORK("Network"), MOVEMENT("Movement"), RENDER("Render"), MISC("Misc");

    public final String label;
    Category(String label) { this.label = label; }
}
