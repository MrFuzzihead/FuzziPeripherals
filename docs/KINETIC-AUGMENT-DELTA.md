# P++ Nano Bots → Kinetic-Augment Delta

Status: partially implemented for player hosts in K1 and K2. This is a design note for the later,
separate entity-control track (phase 2 in
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md)); see
[`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md) for the locked
module-attachment and storage plan, not part of
the current glasses implementation. N5 completes the v1 neural-interface foundation (item-hosted
computer, terminal, and glasses link). K0 implemented and manually validated the internal neural
module seam, bounded module storage and `neural.listModules`/`hasModule`/`getModule` discovery. K1
implements the player-host kinetic module with five safe self-control actions (`look`, `launch`,
`swing`, `use`, `walk`), automatic self-permission for the actively worn owner while enabled and
allowed, bounded action budget/cooldowns and deterministic cleanup (automated validation passed;
manual validation complete on computer 34). K2 adds physical module items `kinetic_augment`
(`fuzziperipherals:kinetic`) and `peripheral_bay` (`fuzziperipherals:peripheral_bay`), the owner-only
Neural Module Bay GUI, the physical Kinetic Augment requirement under the opt-in `[neural]
kineticEnabled` master gate, and the Peripheral Bay fixed `list`/`wrap` hardware surface with
explicit rack-registered block hardware and NBT hardware preservation (automated validation
covered; manual validation pending on computer 34). Chip variants, mob hosts, advanced kinetic
actions, hybrid CC side-peripheral exposure and nano/swarm remain deferred; infection persistence,
mixins, remote OS input and chat injection are excluded.

P++ nano bots are **not being ported as a separate feature**. The useful concepts are
merged into the future entity-control/kinetic-augment track. This note records only the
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

A future kinetic system may not need the projectile/infection mechanic, but it does need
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
to a kinetic augment only with:

- range limits
- line-of-sight/permission policy where relevant
- protection/ownership checks
- AI-state restoration when control ends

### 4. Instruction budget / multi-host association

P++ supports many infected entities associated with one antenna and consumes an
instruction budget per action. A kinetic system should decide whether it wants:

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

A kinetic augment should have:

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
