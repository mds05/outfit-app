package com.mdshahriar.outfit;

class ItemNotFoundException extends RuntimeException {
    ItemNotFoundException() {
        super("That item is no longer in your wardrobe.");
    }
}
