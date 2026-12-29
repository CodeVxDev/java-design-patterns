package dev.codevx.patterns.facade.handrolled;

/** What is being bought, for how much, in cents. */
public record Cart(String id, long total, boolean vip) {}
