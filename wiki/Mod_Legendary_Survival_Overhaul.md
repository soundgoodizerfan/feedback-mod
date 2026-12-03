# Legendary Survival Overhaul Compatibility

**Optional.** Legendary Survival Overhaul (LSO) gives the player a body temperature, thirst and a temperature icon on the HUD. With both mods installed, Feedback's world drives them.

## Body temperature

- **Rooms.** Feedback's [room temperature](Heat.md#room-temperature) for the dimension (with the season shift from [Serene Seasons](Mod_Serene_Seasons.md)) replaces LSO's own dimension and season effects. LSO's biome, altitude, night, weather, wetness and sprint effects stay. The body scale is in Tu: **20 Tu** is normal body temperature and **40 Tu** is the Nether's heat.
- **Machines.** A hot or cold Feedback machine within **5 blocks** warms or chills you, less with distance. Fires count by their flame temperature, and vessels and other thermal bodies by their temperature. One machine adds a limited amount and all machines together a limited amount, so a crowded forge room is hot but bounded.
- **Armor.** Worn modular [armor](Armor.md) insulates by what its parts are made of: poor heat conductors (leather, cloth, wood) insulate and metal plate does not. The chest piece counts most, then legs, then head and feet. LSO treats the result as the armor's thermal resistance.

## Boiler and Ice Box

While running, LSO's own Boiler and Ice Box also act as [heat sources](Heat.md#heat-sources-have-a-facing) for Feedback blocks and items, facing the way the block faces.

- **Boiler:** a weak **200 Tu** source. The block in front of it gets the full heat, and the blocks beside it get the side share, about **92 Tu** in a 20 Tu room. That is enough to cook food in a chest there.
- **Ice Box:** a cold source **30 Tu** below [room temperature](Heat.md#room-temperature) in front of it, with the side share beside it. It chills a [Reactor](Reactor.md) that no heat reaches and serves as the cold side of a [Thermoelectric Generator](Thermoelectric_Generator.md).

## Food and drink

Finishing a Feedback food or dish hydrates by its nutrition times its water share: a thin soup hydrates well and dry bread barely. A meal far from room temperature warms or chills you for a while, stronger and longer the further it is from room temperature. A wet meal counts as a drink for LSO's drink effects. See [Food](Food.md).

## Fluids

Drinking a placed Feedback fluid has a cost: **Brine** dehydrates and sickens, and **Lye**, **Hydrochloric Acid**, **Sulfuric Acid** and **Hypochlorite Bleach** poison.

## Reading the body

LSO's icon and its word states work as they do without Feedback. While you carry a Feedback temperature instrument (the [Thermometer](Instruments.md#thermometer)), a line **Body: N Tu** shows above the left end of the hotbar. It reads to a tenth of the instrument's step, which is **2.5 Tu** for the Thermometer. It is hidden while LSO's own thermometer is worn, which shows its own number.
