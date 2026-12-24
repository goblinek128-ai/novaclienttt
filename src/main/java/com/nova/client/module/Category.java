package com.nova.client.module;

public enum Category {
    COMBAT("Combat"), NETWORK("Network"), MOVEMENT("Movement"), RENDER("Render"), PLAYER("Player"), MISC("Misc"), CLIENT("Client");

    public final String label;
    Category(String label) { this.label = label; }
}
