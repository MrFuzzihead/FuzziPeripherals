# P++ Nano Bots → Neural Control Module Delta

Status: implemented in the first-release Neural Control track (N1–N5, K0–K5b, K7) and extended to
mob hosts and config-gated advanced actions; full details are in
[`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md) and
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md). The owner-only
single-host contract, physical module items, Neural Module Bay, Peripheral Bay, 54 fixed Neural
Control methods, bounded/audited actions, runtime-state restoration and Remote Neural Links are
implemented and validated. Hybrid CC side-peripheral exposure, cross-player sharing, swarm leases
and K6 remain post-release/hard-deferred ([`STRETCH-GOALS.md`](STRETCH-GOALS.md)); infection,
mixins, remote OS input and blind chat injection remain excluded.

P++ nano bots are **not being ported as a separate feature**. The useful concepts are
merged into the future entity-control/Neural Control track. This note records only the
features P++ has that Plethora's kinetic augment does not.

## Plethora kinetic baseline

Plethora's kinetic augment already covers the core host-control surface:

- `disableAI` / `enableAI`
- `walk`, `launch`, `look`
- `swing`, `use`
- Host-specific actions such as `explode`, `teleport`, `shoot`, `propel`
- Player and mob hosts, through a neural-interface/module host

## P++ features not covered by Plethora's baseline

### 1. Infection/control lifecycle

P++ does not merely bind a module to a host. It:

- Launches a swarm projectile.
- Marks the hit entity with extended properties.
- Stores an instruction budget per entity.
- Associates infected entities with an antenna registry.
- Removes the association when the budget reaches zero or the entity dies.

A future neural control system may not need the projectile/infection mechanic, but it does need
an explicit **control lease/budget** concept so one computer cannot control an entity
forever by accident.

### 2. Remote player input injection

P++ exposes player-only controls beyond movement:

- `click` / `clickRelease`
- `keyPress` / `keyRelease`
- `mouseMove`
- `whisper` / chat injection

This is materially different from Plethora's `swing`/`use` item actions. It is also much
more dangerous. Any future implementation needs:

- explicit opt-in and owner/permission checks
- rate limits and key allow/deny policy
- no blind chat injection into other players
- audit/logging for remote input events

### 3. Mob targeting and navigation

P++ exposes mob-specific controls:

- `setTarget`
- `setAttackTarget`
- `setMovementTarget`
- `setTurnAngle`
- `toggleJumping`

Plethora covers `walk`/`look`, but not this target/navigation surface. These can be added
to a Neural Control module only with:

- range limits
- line-of-sight/permission policy where relevant
- protection/ownership checks
- AI-state restoration when control ends

### 4. Instruction budget / multi-host association

P++ supports many infected entities associated with one antenna and consumes an
instruction budget per action. A neural control system should decide whether it wants:

- one host per computer,
- one host per module,
- or a capped set of hosts with explicit leases.

### 5. Infection presentation and cleanup

P++ has a swarm projectile, client swarm rendering, antenna association and extended
properties. The useful non-visual parts are the explicit association and cleanup rules;
the projectile/rendering can be redesigned independently.

## What to ignore from P++

- Mixins/accessors for entity AI and GUI state.
- The `IExtendedEntityProperties` storage model as a permanent API.
- Blind chat/input injection.
- Unlimited or implicit control leases.
- The exact projectile/infection mechanic unless it is deliberately redesigned.

## Suggested future contract

A Neural Control module should have:

1. A host/session object with explicit attach/detach.
2. A permission model for players versus mobs.
3. A bounded action budget or cooldown.
4. A defined set of safe actions (`walk`, `look`, `swing`, `use`, `launch`).
5. Opt-in advanced actions (`teleport`, `explode`, `shoot`, remote input) behind config
   and permissions.
6. Deterministic cleanup on logout, death, dimension change, module removal and world
   unload.

P++ unique features are therefore preserved as **design requirements**, not as a direct
nano-bot port.
