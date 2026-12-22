# P++ Nano Bots → Neural Control Module Delta

Status: implemented for player hosts in K1/K2 and extended to mob hosts and config-gated advanced
actions in K3. This is a design note for the later,
separate entity-control track (phase 2 in
[`NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md`](NEURAL-INTERFACE-IMPLEMENTATION-PLAN.md)); see
[`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md) for the locked
module-attachment and storage plan, not part of
the current glasses implementation. N5 completes the v1 neural-interface foundation (item-hosted
computer, terminal, and glasses link). K0 implemented and manually validated the internal neural
module seam, bounded module storage and `neural.listModules`/`hasModule`/`getModule` discovery. K1
implements the player-host Neural Control module with five safe self-control actions (`look`, `launch`,
`swing`, `use`, `walk`), automatic self-permission for the actively worn owner while enabled and
allowed, bounded action budget/cooldowns and deterministic cleanup (automated validation passed;
manual validation complete on computer 34). K2 adds physical module items `neural_control_chip`
(`fuzziperipherals:neural_control`) and `peripheral_bay` (`fuzziperipherals:peripheral_bay`), the owner-only
Neural Module Bay GUI, the physical Neural Control Chip requirement under the opt-out `[neural]
controlEnabled=true` master gate (default true), and the Peripheral Bay fixed `list`/`wrap` hardware surface with
explicit rack-registered block hardware and NBT hardware preservation (automated validation
covered; manual validation pending on computer 34). K3 (implemented on `feature/neural-modules-k3`;
automated validation covered, manual validation pending on computer 34) adds persistent custom
per-entity mob neural slots (Forge entity data, not head armor; any non-player entity including
children; right-click attach/eject/death drop; tamed/owned owner restriction; head render where
supported), claim on wear/attach or first non-sneak right-click/open, the temporary debug-only
`neural_debug_connector` mob terminal opener (GUI id 53; owner/range/dimension/lifetime/held checks),
mob host capabilities `host=mob`/`computer=true`/`glasses=false`/`modules=true`, single-host
owner-bound implicit permission, and the 17-method Neural Control surface: existing `look`/`launch`/`swing`/
`use`/`walk`, new safe `disableAI`/`enableAI`/read-only `isWalking`, and config-gated `teleport`/
`explode`/`shoot`/`propel`/`setTarget`/`setAttackTarget`/`setMovementTarget`/`setTurnAngle`/
`toggleJumping` behind default-off `controlTeleportEnabled`/`controlExplodeEnabled`/
`controlShootEnabled`/`controlPropelEnabled`/`controlTargetingEnabled` plus `controlTeleportRange=8.0`,
`controlShootMaxPotency=1.0`, `controlPropelMax=2.0` and `controlTargetRange=32.0`. Advanced actions
are audited, share budget/cooldown, and validate host capability/protection/range/LOS where
applicable. AI/navigation/target/look/jump overrides are runtime-only transient state restored on
all source/module/host invalidation paths with no entity/module NBT persistence of AI disable and no
rollback of committed effects; disabled/missing module entries remain inertly preserved without
auto-prune. Chip variants, hybrid CC side-peripheral exposure and nano/swarm remain deferred;
infection persistence, mixins, remote OS input and chat injection are excluded. K4 (implemented on `feature/neural-modules-k4`) adds real `swing` entity attacks (players and mob hosts; block digging deferred
to K5a) and real player-host `use` item/block/entity interactions (including bow charge/release and
item completion), while flipping the five K3 advanced gates to opt-out defaults (`true`). Hybrid CC
side-peripheral exposure is deferred to K7/later; K5a (implemented on `feature/neural-modules-k5a`)
adds block digging via `dig`/`stopDigging` and capability-based mob `use` (food/bow); K5b
(implemented on `feature/neural-modules-k5b`) adds the AI/host-control expansion (54 fixed neural control
methods total, all K5b gates opt-out true); the K6 external-mod capability seam is hard-deferred and
not planned.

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
