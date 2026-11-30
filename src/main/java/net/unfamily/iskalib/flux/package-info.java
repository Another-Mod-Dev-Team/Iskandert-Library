/**
 * Unknown Flux — internal long energy for specific Iskandert mechanics.
 *
 * <p>Normally mods should use Forge Energy (FE). Unknown Flux exists for isolated systems that
 * need a {@code long} pool with <b>no</b> direct FE conversion or cable network exposure.
 *
 * <p>Optional mods that only care when UF is actually shipped by another mod should query
 * {@link net.unfamily.iskalib.flux.UnknownFlux#isActivelyUsed()} (default {@code false} until a
 * provider calls {@link net.unfamily.iskalib.flux.UnknownFlux#markActivelyUsed()}).
 */
package net.unfamily.iskalib.flux;
