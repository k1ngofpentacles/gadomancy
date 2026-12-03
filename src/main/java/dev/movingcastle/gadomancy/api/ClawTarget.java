package dev.movingcastle.gadomancy.api;

/**
 * Forwarder until Horizons switches (lq-118); remove after. The claw target interface now lives in Castle Lib
 * ({@link dev.movingcastle.castlelib.shared.claw.ClawTarget}); this keeps the old name for compiled callers.
 */
@Deprecated
public interface ClawTarget extends dev.movingcastle.castlelib.shared.claw.ClawTarget {
}
