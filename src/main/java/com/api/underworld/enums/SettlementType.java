package com.api.underworld.enums;

public enum SettlementType {

    VILLAGE(7, 7),

    KINGDOM(9, 9);

    private final int minimumWidth;
    private final int minimumHeight;

    SettlementType(int minimumWidth, int minimumHeight) {
        this.minimumWidth = minimumWidth;
        this.minimumHeight = minimumHeight;
    }

    public int getMinimumWidth() {
        return minimumWidth;
    }

    public int getMinimumHeight() {
        return minimumHeight;
    }

    public boolean supportsSize(int width, int height) {
        return width >= minimumWidth && height >= minimumHeight;
    }
}