# Class diagram

Relationships below are the ones in the Java sources after this branch. `AlienDisposition` is shown because it is in the original project. Nothing references it.

```mermaid
classDiagram
    class SpaceEntity {
        <<abstract>>
        +getName()
        +getDescription()*
    }
    class Planet
    class Alien
    class Resource
    class Encounter {
        <<interface>>
        +negotiate(CrewMember)
        +trade(Resource)
        +fight(CrewMember)
    }
    class CrewAbility {
        <<interface>>
        +performSpecialAction(CrewMember)
    }
    class CrewMember
    class Starship
    class GameEngine
    class PlanetType {
        <<enumeration>>
    }
    class AlienType {
        <<enumeration>>
    }
    class AlienDisposition {
        <<enumeration>>
    }
    class ResourceType {
        <<enumeration>>
    }
    class CrewRole {
        <<enumeration>>
    }

    SpaceEntity <|-- Planet
    SpaceEntity <|-- Alien
    SpaceEntity <|-- Resource
    Alien ..|> Encounter
    CrewMember ..|> CrewAbility
    Planet --> PlanetType
    Planet o-- Resource
    Planet o-- Alien
    Alien --> AlienType
    Resource --> ResourceType
    CrewMember --> CrewRole
    Starship o-- CrewMember
    Starship --> ResourceType
    GameEngine --> Starship
    GameEngine o-- Planet
```

`GameEngine` composes the planets and references one ship. `Planet` owns the lists it generates. `Starship` owns its crew list and a map of cargo amounts. `Alien` is the only `Encounter`.
