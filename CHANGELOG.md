# Changelog

## Unreleased

- Turn the original Galaxy of JavaQuest classes into a local game with a Spring Boot API, H2 saves, and a browser chart.
- Repair `Encounter`'s package, the empty `CrewAbility`, and the `Starship` methods `GameEngine` already called.
- Add seeded planets, expedition snapshots, single-player scoring, and a two-ship room on one seed.
- Adjust the original tests so they follow the actual negotiate, fight, and repair rolls instead of asserting that a random success always happens.
