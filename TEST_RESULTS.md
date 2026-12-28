# Test results

`./mvnw test` passed.

- `GameTest` covers crew, aliens, resources, cargo limits, fuel, and the original negotiate / fight / repair rolls. Hostile aliens never negotiate. Peaceful aliens never fight. The random successes are checked over many tries, because a single call is not guaranteed.
- `GameEngineTest` checks that one seed builds two identical sectors, that a ship with no fuel cannot survey, and that `export` / `resume` returns the same expedition, including the survey score of 100.
- `ApiFlowTest` creates a commander, launches, recruits, surveys, collects when a deposit exists, drops every in-memory engine, reads the expedition back from H2, and files a leaderboard row. A second test opens a room, joins a second commander, launches, and checks that both ships see the same planet description. Exploring on one ship does not raise the other ship's score.

`cd frontend && npx tsc --noEmit` passed.

Played in the browser at http://127.0.0.1:5173:

- Created commander Yeamin and ship Browser One.
- Surveyed Planet-1. Fuel went from 100 to 94 and the score to 100. The world was terrestrial, with Crystal Formation, Natural Gas, and one peaceful crystalline alien.
- Recruited Spock.
- Collected Natural Gas. Score became 185. Fuel rose by 40, then the later contact spent fuel.
- Negotiation succeeded for +140.
- Spock's special action succeeded for +40.
- Fighting that peaceful alien failed, as `Alien.fight` requires a hostile alien, and the failed fight spent extra fuel. Fuel ended at 120 and the score at 365.
- Filed the log. The leaderboard showed Yeamin, Browser One, 365, 1 world, SINGLE.
- Opened room WYLZ. A second commander, Guest on the ship Ion, joined through the API and readied. The open page showed Guest without a reload. Launching put both ships on the bridge with the same planet types and inhabitant counts.

The phone-width layout stacks the navigation, the chart, and the readouts. Desktop shows the chart and the console side by side.
