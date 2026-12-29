package dev.codevx.patterns.facade.spring;


/** What is being bought, for how much (in cents), and where it goes. */
public record Cart(String id, String item, long total, String city) {}
