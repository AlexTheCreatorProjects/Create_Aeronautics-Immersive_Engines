package net.alexthecreator.immersive_engines.api.drivetrain;

/** State of a rigid drivetrain group. Ordered from best to worst; discovery keeps the worst it saw. */
public enum NetworkStatus {
    /** Complete and consistent: simulated normally. */
    OK,
    /** A loop with inconsistent gear ratios: the gear train is locked; members cannot turn. */
    JAMMED,
    /** Reaches an unloaded position: frozen (not simulated) until it can be fully read again. */
    INCOMPLETE,
    /** More nodes than the network size limit (4096): frozen. */
    TOO_LARGE,
    /** Complete, but a member's block entity is not ticking (e.g. lazy border chunk, unformed): frozen. */
    MEMBER_UNAVAILABLE
}
