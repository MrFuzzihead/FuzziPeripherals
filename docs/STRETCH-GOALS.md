# FuzziPeripherals Stretch Goals and Post-Release Wishlist

Status: **post-initial-release backlog; not planned for the current release.** Nothing in this
document is part of the K0-K5b Neural Control or K7 Remote Neural Links implementation. These are
design explorations to revisit only after the initial release is stable and only with explicit
re-approval. K7 implements exclusive owner-only remote links for the first release (physical modules, local pairing and
remote mobile terminal access to the owner's own mob hosts); host sharing grants, cross-player
access and player-to-player remote access remain post-release.

Related hard-deferred item: the K6 external-mod Neural Control capability seam
(`IKineticCapable`/`KineticCapabilityRegistry`-style registration, `capabilities()`/`invoke()`) is
hard-deferred and not planned; see
[`KINETIC-MODULES-IMPLEMENTATION-PLAN.md`](KINETIC-MODULES-IMPLEMENTATION-PLAN.md). Its old design
sketch remains there only as reference.

---

# Neural Control post-release follow-ups

The current Neural Control Module is owner-bound and single-host: a player's claimed Neural
Interface or attached mob host is controlled only by its owner. The module supports player and mob
hosts through one catch-all `fuzziperipherals:neural_control` module and physical Neural Control
Chip item. The options below cover three deferred directions:

1. Cross-player neural access
2. Multi-host / swarm lease association
3. Infection / swarm mechanics

## 1. Cross-player neural access

First distinguish what "cross-player access" could mean:

1. **Host sharing:** owner A grants player B scoped access to A's neural host, computer, terminal or
   actions.
2. **Body delegation:** player B consents to player A controlling B's player host/body.
3. **Observation/co-op:** B can view or read-only monitor A's host without controlling it.

### Options

**A. Server-side scoped grants/leases (recommended)**

Add a server-side access/lease service layered on top of `NeuralHostManager`. A lease records the
host/computer identity, owner, guest/controller, scopes, expiry/TTL, optional budget/range rules,
revocation reason and audit fields. Host ownership never changes; every action revalidates the
grant, active host, owner, guest presence and scope. Grants are non-transitive, owner-revocable and
module install/remove/attach/eject stay owner-only.

- Pros: immediate revocation, auditability, scope separation, expiry/budgets, no item duplication
  risks, fits per-action revalidation.
- Cons: new service and authorization context, grant/revoke UI/commands, optional consent handshake
  and persistence decisions.
- Sub-options: owner-only command/GUI grant; target acceptance handshake for body delegation;
  session-only grants first (cleared on logout/restart) vs world-saved persistence.
- Avoid making grants callable directly from Lua where any program on the owner's computer could
  grant access; require owner confirmation or keep grants as a player-GUI/command action.

**B. Pairing handshake with held/worn interfaces**

Both players perform an in-world interaction (for example both hold/wear a Neural Interface and
the target accepts in chat/GUI) to create a short-lived lease.

- Pros: intuitive, explicit mutual consent.
- Cons: still needs the grant/lease service underneath; extra UI/network/event work.
- Use as an optional front end of Option A, not a separate enforcement mechanism.

**C. Permission card/token item**

A physical permission card carried by the guest (legacy P++ style).

- Pros: visible and familiar.
- Cons: copyable NBT/item duplication risk, lost-on-death/keepInventory edge cases, difficult
  scoping/expiry/revocation, conflicts with K3's owner-bound implicit-control decision.
- Recommendation: do not use an item token as authority; an item can at most be a UI bookmark.

**D. Team/radius/open policy**

Any player in a radius or same scoreboard team can access.

- Pros: trivial.
- Cons: weak consent and griefing resistance, poor per-player revocation and audit.
- Recommendation: do not default to this; at most an admin-only secondary policy on top of A.

**E. Transfer/dual ownership of the interface**

Let another player claim or co-own the item/host.

- Pros: simple conceptually.
- Cons: breaks single-owner identity, duplicate guards, item theft/drop semantics and one
  interface = one host/computer rules.
- Recommendation: avoid; model cross-player access as delegation, not ownership transfer.

### Remote terminal options

- Read-only terminal mirror/observe: lowest risk, no input.
- Shared control: multiple viewers send input; needs serialization, visible guest input and audit.
- Single active controller/handover: one user controls at a time; safer than concurrent input.
- Guest API bridge: guest's own computer talks to a leased host through a fixed Lua handle instead
  of sharing the owner's GUI; larger API addition but safer than screen/key sharing.

For player-body delegation, use explicit target acceptance, tight scopes, owner self-protection
(for example preventing a guest from using `attack`/`damage`/`ignite`/`heal` against the host owner)
and instant owner revocation. Start with host sharing/observation before adding body delegation.

Recommended scope split: `observe`, `terminal_read`, `terminal_input`/`terminal_control`, and
kinetic category scopes (for example movement, basic interaction, combat, vitals, advanced). Module
management, attachment, ejection and ownership remain owner-only.

## 2. Multi-host / swarm lease association

Current behavior: one interface maps to one host/computer; different interfaces can already host
different mobs concurrently, but there is no grouping, shared controller view, lease budget or
explicit attach/lease Lua API.

### Options

**A. Lease/group registry over independent hosts (recommended first step)**

Keep the existing one-interface/one-host model. Add server-side lease groups referencing multiple
host IDs/entity UUIDs. Each mob still carries its own interface (or a future node item), preserving
existing host lifecycle, duplication defenses, rendering and cleanup. A group lease grants one
guest/controller access to the group's hosts with capped member count, per-host or shared action
budgets, TTL, revocation and audit. Cleanup follows host death/unload/unwear/removal/config disable/
dimension/logout/server stop.

- Pros: lowest-risk fit with existing `NeuralHostManager` and tests; no rewrite of
  `NeuralModuleContext`; supports cross-player delegation across multiple hosts.
- Cons: each mob still requires a host item/computer; one Lua computer does not automatically
  control every group member unless a group/selection API is added.

**B. One controller + lightweight node chips**

A worn/held controller authorizes cheap Neural Node/transponder chips attached to mobs. One
controller/computer/group owns the node list. Requires generalizing
`MobNeuralSlot`/`NeuralHostManager` beyond `ItemNeuralInterface`, association storage, member
selection and possibly alternate rendering/sync.

- Pros: closest to the one-controller-many-drones swarm model and lower per-mob item cost.
- Cons: more code, duplicate/nesting edge cases and tests.

**C. Composite `SwarmHost` / one interface bound to many entities**

One interface item/host ID represents multiple entities with a composite host/API.

- Pros: true single-interface swarm.
- Cons: breaks current one-interface = one-entity assumptions, duplicate guard, host identity,
  rendering/sync, per-host module context and most module tests. Not recommended unless
  single-interface multi-body control is a hard requirement.

**D. P++-style antenna block/upgrade with radius registry**

New block/module/upgrade scans/tags mobs in a radius and registers them with an antenna.

- Pros: recognizable P++ flavor.
- Cons: new content, area scanning, persistence/presentation, protection and griefing rules.
- Better added later as an optional front end over a lease manager.

**E. Explicit attach/lease Lua API**

If scripts need to manage groups, add a fixed-method group handle (for example a separate
`fuzziperipherals:swarm` module with `list()`/`host(hostId)` or `wrap(...)` mirroring the
Peripheral Bay `list`/`wrap` pattern). Do not overload the 54-method Neural Control object with
dynamic methods or add host parameters to every kinetic method. Per-host module handles stay bound
to one host; a group/swarm handle only lists/wraps hosts and lease metadata.

Recommended: start with Option A (lease groups over independent hosts), add a fixed group/swarm
handle only when scripting multi-host selection is required, and defer lightweight node chips
(Option B) until item cost or the swarm fantasy justifies the extra machinery. Persist groups in
server-side saved data if they must survive restart; avoid copyable item NBT as authority.

## 3. Infection / swarm mechanic

The current plan deliberately excludes P++-style infection, mixins and arbitrary extended-property
storage. Revisiting this requires an explicit policy reversal.

### Options

**A. No infection mechanic (current status quo)**

Swarm means a lease group of deliberately attached hosts only.

- Pros: no griefing/contagion/duplication risks; no policy change.
- Cons: misses P++ flavor.

**B. Delivery-only swarm projectile/node (recommended if infection flavor is wanted)**

A projectile/device applies a bounded, expiring node/lease to one eligible entity; it does not
spread on its own. Implementation could generalize the mob slot to accept a cheap Neural Node item
or use bounded Forge entity data (`fuzziperipherals_neural_swarm`) matching the existing
`MobNeuralSlot` pattern, with no mixins or arbitrary extended-property classes. The node records
owner/controller/lease ID, TTL, budget and group membership; cleanup covers expiry, budget
exhaustion, death, dimension change, logout, host loss and server stop. Optional visual marker/sync
follows existing attachment sync patterns.

- Pros: captures most of the P++ feel with bounded explicit control; reuses the lease/host cleanup
  model.
- Cons: new item/projectile/entity-data schema and a locked-rule reversal.

**C. Bounded chain infection**

Nodes can spread to nearby eligible mobs within radius/chance/caps.

- Pros: closest to P++ infection swarm behavior.
- Cons: balance/griefing/performance/recursion risk, lineage ambiguity, persistence and visual
  complexity. Needs hard caps, TTLs, per-owner limits, player-target exclusion and a global kill
  switch; only pursue after delivery-only nodes are stable and explicitly requested.

**D. Full P++ extended-properties/mixin port**

Reject: conflicts with framework safety, portability and cleanroom rules.

Recommended: if revisited, use delivery-only bounded nodes first, no autonomous chain spread, no
mixins, strict caps and opt-in/config-gated behavior. Treat "infection" as a delivery/presentation
theme over the shared lease model.

## Recommended unified architecture

1. **Core `NeuralLeaseManager`:** lease ID, owner/grantor, controller (player UUID or computer ID),
   host references (host ID/entity UUID/computer ID), scopes, TTL/expiry, per-host/group action
   budgets, source (`owner_grant`, `swarm_node`), status. Server-thread only; revalidated on every
   terminal/action; owner always authoritative; non-transitive; instant revoke; deterministic
   cleanup wired into existing invalidation and tick paths; audit grant/revoke/use/denial.
2. **Persistence:** session-only leases first; world-saved data only if persistence is required;
   avoid item NBT authority because interfaces can be copied/dropped.
3. **Cross-player:** owner-only command/GUI plus optional target acceptance handshake; separate
   observe/terminal/kinetic scopes; start with host sharing/read-only terminal; body delegation is a
   later high-risk scope with owner protection.
4. **Multi-host:** lease groups over independently hosted mobs first; optional lightweight node
   chips and fixed group `list`/`wrap`-style handle later; never break per-host module handles.
5. **Infection:** optional bounded delivery-only node projectile, no mixins, no autonomous spread
   initially; chain spread only with strict caps and a separate approval.
6. **Scope guard:** remote OS input/chat remains excluded unless a later security review explicitly
   approves a bounded policy; no `java.awt.Robot`, keylogging, blind chat injection or
   client-authoritative control.

## Decisions to settle before any implementation

- Cross-player semantics: host sharing/terminal access first, or player-body delegation?
- Target acceptance handshake required? Session-only or persistent grants?
- Which kinetic categories can a guest use? Are `vitals`, `attack`, `ignite` and item `use`
  separately scoped or excluded by default?
- Remote terminal: read-only mirror, single-controller handover or shared input?
- Swarm model: lease groups over existing interfaces first or lightweight node chips immediately?
- Group Lua surface: separate fixed `swarm`/group handle now or server-side leases/terminals only?
- Infection depth: none, delivery-only nodes, or bounded chain spread? Persistence and drop rules?
- Naming/IDs for any future addressable host or lease APIs; compatibility with the current
  `fuzziperipherals:neural_control` module and no-kinetic-alias policy.
