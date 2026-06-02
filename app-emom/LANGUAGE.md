# Language

Shared vocabulary for discussing the EMOM timer's architecture. Use these terms exactly — don't substitute "component," "service," "API," or "boundary."

## Terms

**Module**
Anything with an interface and an implementation. Deliberately scale-agnostic — applies equally to a function, class, package, or tier-spanning slice.
_Avoid_: unit, component, service.

**Interface**
Everything a caller must know to use the module correctly. Includes the type signature, but also invariants, ordering constraints, error modes, required configuration, and performance characteristics.
_Avoid_: API, signature (too narrow).

**Implementation**
What's inside a module — its body of code. Distinct from **Adapter**: reach for "adapter" when the seam is the topic; "implementation" otherwise.

**Depth**
Leverage at the interface — the amount of behaviour a caller (or test) can exercise per unit of interface they have to learn.
- **Deep** = large behaviour behind a small interface
- **Shallow** = interface nearly as complex as the implementation

**Seam** *(from Michael Feathers)*
A place where you can alter behaviour without editing in that place.
_Avoid_: boundary (overloaded with DDD's bounded context).

**Adapter**
A concrete thing that satisfies an interface at a seam.

**Leverage**
What callers get from depth. More capability per unit of interface they have to learn.

**Locality**
What maintainers get from depth. Change, bugs, knowledge, and verification concentrate at one place rather than spreading across callers.

## Principles

- **Depth is a property of the interface, not the implementation.**
- **The deletion test.** Imagine deleting the module. If complexity vanishes, it was a pass-through. If complexity reappears across N callers, it was earning its keep.
- **The interface is the test surface.** Callers and tests cross the same seam.
- **One adapter = hypothetical seam. Two adapters = real seam.** Don't introduce a seam unless something actually varies across it.

## Project-specific notes

- The **TimerEngine** is a deep module — state machine, loop, alert scheduling, round tracking behind a small set of methods.
- The **FlowTimerViewModel** is a thin orchestrator (deletion test: its lifecycle scoping and persistence would need to be replicated by callers).
- **AlertPlayer** has two adapters (Android + iOS), confirming it's a real seam.
- **TimerPreferences** has two adapters (SettingsTimerPreferences + FakeTimerPreferences), confirming it as a real seam.
