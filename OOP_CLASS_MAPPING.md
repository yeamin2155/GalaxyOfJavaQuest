# How the original classes are used

| Original type | Role now |
| --- | --- |
| `SpaceEntity` | Abstract name and id for `Planet`, `Alien`, and `Resource`. Unchanged. |
| `Planet` | Generated from a shared `Random` so a room seed rebuilds the same worlds. `takeResource` removes a deposit the original `collectResource` only peeked at. `restore` rebuilds a saved world. |
| `PlanetType` | Still chooses which resources a world generates. |
| `Resource`, `ResourceType` | Cargo and deposits. Collecting `FUEL` also calls `Starship.refuel`. |
| `Alien`, `AlienType` | Contact. The service calls `negotiate`, `trade`, or `fight` and does not reimplement the roll. |
| `AlienDisposition` | Still unused. Hostility remains the boolean `Alien` already stored. Replacing that boolean would have changed every constructor the tests call. |
| `Encounter` | The alien contact interface. Its package is now `GalaxyOfJavaQuest`, matching the classes that implement and mention it. |
| `CrewMember`, `CrewRole` | Recruiting uses the original constructor. Skill numbers still come from `initializeSkills`. |
| `CrewAbility` | The interface `CrewMember` already implemented. The file was empty, so the method `performSpecialAction` is now declared there. |
| `Starship` | Holds crew, fuel, and cargo. The extra constructor and `addResource(Resource)` exist because `GameEngine` already called them. `removeCrewMemberAt` removes by index because the old code removed from a copied list. `restoreState` reloads a save without passing through the four-person recruit check. |
| `GameEngine` | The expedition. `begin`, `explore`, `collect`, `recruit`, `dismiss`, `encounter`, and `special` are the commands. `playConsole` is the old numbered menu on top of those commands. `export` / `resume` persist the flight. |
| `GalaxyOfJavaQuestGame` | Original sample `main`, plus `--console` to play the menu. |

New types sit outside the original package, except `ActionResult` and `SavedExpedition`, which are the engine's return value and its save format.

A successful alien action is recorded once per alien and action. The original methods do not remember that a fight already happened, so a player could otherwise call `fight` forever. Failed attempts can be retried. That limit is recorded in the save.

Trade, after `Alien.trade` returns true, removes up to five units of something in the hold and adds four `RARE_ARTIFACT`, or adds `FOOD` when the hold was empty. The original method returned a boolean and did not move cargo. The move uses `Starship.removeResource` and `addResource`.
