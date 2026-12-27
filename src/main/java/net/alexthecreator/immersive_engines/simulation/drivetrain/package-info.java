/**
 * Addon-owned high-speed (IE-RPM) drivetrain network, separate from Create's kinetic network.
 *
 * <h2>Units</h2>
 * <ul>
 *   <li><b>IE-RPM</b>: revolutions per minute of the component's own shaft (1 IE-RPM = 1 rev/min, ω = RPM·2π/60).
 *       The engine crankshaft speed in RPM is its output speed in IE-RPM. Speeds are magnitudes: rotation
 *       direction is not modelled (gearboxes do not reverse anything).</li>
 *   <li><b>Torque</b> N·m, <b>power</b> W (P = τ·ω), <b>inertia</b> kg·m² — the same units as the engine.</li>
 * </ul>
 *
 * <h2>Model</h2>
 * All components joined through connected ports form one <b>rigid group</b> ({@link HighSpeedNetwork}): every node
 * turns at a fixed multiple {@code k} of one reference speed (k comes from the gear ratios along the path).
 * Shafts, gearboxes and clutches are massless and lossless; only {@link RotatingMember}s (engines, consumers) have
 * inertia and torque. Each tick {@link DrivetrainSolver} integrates the group:
 * <pre>
 *   J_eq = Σ J_i·k_i²            D = Σ k_i·τ_drive,i(k_i·n)      R = Σ k_i·τ_resist,i(k_i·n)
 *   J_eq · dω_ref/dt = D − R      (ω_ref ≥ 0; at rest it only starts when D &gt; R)
 * </pre>
 * Several engines on one group simply add their torques (rigid coupling, no averaging); a stopped engine on the
 * group is dragged along and acts as a load. When groups join (clutch engaged, block placed) their common speed is
 * the angular-momentum-conserving one, ω_ref = Σ k_i·J_i·ω_i / J_eq, which is also how a running engine can
 * mechanically turn over (bump-start) another engine.
 *
 * <h2>Topology</h2>
 * The topology is derived from blocks (their states are the source of truth) by a bounded breadth-first search
 * ({@link NetworkTopology}) and cached per level ({@link HighSpeedNetworkManager}); nothing about topology is saved.
 */
package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember;
