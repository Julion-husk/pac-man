package pacman;

/** Lifecycle states of a ghost. */
public enum GhostState {
    IN_HOUSE,    // bobbing inside the pen, waiting to be released
    LEAVING,     // animating out through the door
    NORMAL,      // chasing / scattering (decided by the global mode)
    FRIGHTENED,  // blue, fleeing, edible
    EATEN,       // eyes only, returning to the pen
    ENTERING     // animating down into the pen to regenerate
}
