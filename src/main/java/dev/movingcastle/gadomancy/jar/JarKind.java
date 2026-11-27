package dev.movingcastle.gadomancy.jar;

/** Which host jar behaviour a Gadomancy jar block follows (G3-1). */
public enum JarKind {
    /** A plain warded jar (host {@code BlockJar} rules). */
    NORMAL,
    /** The void jar's two rules, copied (its block entity is final): unbounded insert with the excess voided, a flux leak of 1 in 250. */
    VOID,
    /** The mirrored jar: a plain jar that joins a network by id (see {@link MirrorNetworks}). */
    MIRRORED
}
