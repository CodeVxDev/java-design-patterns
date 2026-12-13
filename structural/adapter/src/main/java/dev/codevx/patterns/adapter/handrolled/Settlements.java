package dev.codevx.patterns.adapter.handrolled;

/** What the bank has collected so far, in cents. Money on its way back from the bank, for the opposite conversion. */
public interface Settlements {
  long settled();
}
