package com.bromax.exofall.port;

/** 1.20's InteractionResult; 1.12 interaction hooks only want "handled or not". */
public enum InteractionResult {
    SUCCESS, CONSUME, PASS, FAIL;

    public static InteractionResult sidedSuccess(boolean client) {
        return client ? SUCCESS : CONSUME;
    }

    public boolean consumesAction() {
        return this == SUCCESS || this == CONSUME;
    }
}
