# Quest fixes

The original game has places where a quest can get stuck for good. This list names every one that the port repairs, quest by quest, and tells you **where to look**.

> **Not in 0.9.0.** These fixes come with the next version, for the PS5 and the Steam Deck.
>
> **Spoilers:** this page tells where things are and how quests go on.

**How they were tested:** most were tried on a PC by putting a quest at the step where it gets stuck, not by playing each quest from start to finish. If a quest still stops for you, please open an [Issue](https://github.com/Aykoth/Exiled-Kingdoms-Recompiled/issues) with the quest's name and the last lines of its journal entry.

Your copy of the game is not changed. Fixes work with saves you already have, except where noted.

## Fixes that help in every quest

| What went wrong | What happens now |
| --- | --- |
| A hidden door was on the only way on, and with little Awareness you could never notice it | Stay close to the door, within about ten steps, for **30 seconds**. It is then found, at any Awareness. The places are in the [list of hidden doors](#hidden-doors) |
| A quest item left on the ground or in an opened chest was gone when you came back later | It lies where you left it, also after saving and loading |
| A person you need was killed by a wandering monster and stayed dead | Twelve quest givers, for example Janod, Cordelia and Captain Torden, come back once you have been away from the area for a while. Those **you** attacked stay dead, and so do people who were already dead in an older save |
| A talk opened without any answer to choose, and you could not leave it | There is always a way to leave |
| A scene began but its talk never opened, for example after a stutter | Stay near the person for a few seconds and the talk opens again |
| A companion sent home while knocked out lay on the floor there forever | They get up after a few seconds |
| Companions told to wait outside came back at one door only | They join you again once you are outdoors |

## Quest by quest

### A Fair Deal
Janod in Kingsbridge called the deal off for good when he met Adaon. The deal now waits until the two have made peace, and Janod stays in **Kingsbridge** until it is done. Saves where it was called off are repaired.

### A Hard Bargainer
The golem below **Lannegar Mine**, in the City of the Ancients, is the only way to the Temple of the Sleepers. His answer needed Intellect 1 without telling you. It no longer does. Saves where he never spoke of the temple are repaired: talk to him again.

### A Key to the Past
If Trix's talk in the **Tower of Tremadan** did not open, it never came again. Stay near him.

### A Mad Wizard
- If you left the storeroom in the **New Garand** sewers before the werewolf was dead, you were never let in again. Ask the merchant once more, with **Adaon in your party**.
- If the werewolf's talk did not open, stay near him.
- Janod took reputation from you again at every meeting. He now does it once.

### A Mysterious Letter
- The main story stopped if you no longer carried the letter. You don't need it any more at the magistrate's body.
- The magistrate's house in **New Garand** let nobody out who came back too early. The door now opens.
- Adaon could be gone for good if you sent him away before his talk in the sewers. He can now be found in **New Garand**.

### A Warrior's Honor
You could sell Azaph's Ring of Elements, and then nobody could finish the quest. The quest now goes back to the search, and the ring is **where you first found it**.

### A Web of Terror
- Sargos was missing in **New Garand** or in **Jabal Grotto** if you had been there shortly before. He now appears.
- Talking to him again after the fight with Lady Xidar threw the quest back and closed his barrier. That no longer happens, and saves with this problem are repaired.

### A Wild Mystery
If the druid's talk in **Rhonata Cave** did not open, it never came again. Stay near him.

### An Initiate's End
You could sell the Silvery Mace. The quest now goes back to the search, and the mace is **where you first found it**.

### An Odd Couple
Only a character with Intellect 1, or Hirge, could see that Gurr is human. The answer is now open to everyone. Talk to Gurr in the **Zamohr Mountains** and he gives you the Small Brass Key.

### Call of the Blood
- The only way on in **Castle Storme** is a hidden door, and you cannot leave the castle before the end. Wait near it for 30 seconds.
- In the **Temple of Blood**, Eirenda's cage stayed shut if the Baron died too early, was gone, or never started to fight. He now fights or comes back, and if he is dead the cage opens.

### Cold Trail
Hidalix is behind a hidden door in the **Forsaken Fortress**. Wait near it for 30 seconds.

### Defending the Outpost
Only Xerla could start the night of the attack. If she is dead, go to the outpost in the **Iross Highlands**: the attack starts without her.

### Don't Shoot the Messenger!
If you ran from the fight with Rolf Ehrar, he was gone. He is in **Kingsbridge** again. If you kill him, his ruby key is not lost: see [the ruby keys](#the-seven-ruby-keys).

### Honor among Thieves
- If you ran from the fight with Rolf in **Freetown**, he was gone. He is there again.
- If Rolf died and nobody was left to report to, the quest stayed open. Visit the **Seventh House** and it ends.

### Lady of the Night
- If you ran from the Night Lord, he never came back. Go to the statue in **Icemist** and he is there again.
- The way to the heart in the **Desecrated Ruins** has three hidden doors. Wait near each for 30 seconds.

### Lost in a Good Book
- The gates in the **Grey Library** in Freetown stayed shut if you had been there shortly before the quest. They now open.
- The giants' food could be missing. Once you have made the deal with them, it is in a **barrel in Xialdar Cave**.
- If you ran from the giants in the **Wyvern Mountains**, Sulidar could not be talked to. He is there again **once both giants are dead**.
- Sulidar can still die in that fight. This is one of the quest's own endings: Arkados then gives a smaller reward.

### Three versus Eleven and The Ancient Seal
- **Three versus Eleven:** the governor in **New Garand** could not even be paid by a character with little Intellect and no Personality. He now takes the money.
- **Three versus Eleven:** if one of the three signed letters was lost, nobody signed twice. Three signatures are now enough without the letters.
- **The Ancient Seal:** if you told Hirge to forget about the temple, she was gone, and this quest never began. She is at the altar in **New Garand** and can still speak of her dreams.
- **The Ancient Seal:** if her talk in the **Forbidden Pit** did not open, stay near her.

### Temple of the Sleepers
See A Hard Bargainer for the way there. Two hidden doors in the temple are found after 30 seconds close by.

### The Ark of Lothasan
- **Key cards:** red, blue and orange are on the first deck, green is in the Reactor. If you opened the container and left the card, it is still there.
- **Control Module:** it was missing from its chest if you met the Forsaken first. It is now still in the chest on the **Upper Deck**.
- **Command Bridge:** it locked you in even without the Control Module. It now stays open until you have it.
- **The debate:** if it broke off, the Magister stood there without a word. Stay near him and it begins again, or goes on from the last step.
- **Valeran and the Magister** were missing if you had been there shortly before. They now appear.
- **Tremadan's image** in the **Tower of Tremadan** was missing until you had been away for a while. It is now there at once.

### The Collectionist
- If you left the town, the monster from the three idols was gone, together with the reward and your reputation. Go back to Amaryl in **Nivarian** and it is there again.
- The gas room with the third idol, in **Azagul tomb**, could not be opened from inside without Awareness 2 or Adaon. Look at the odd **wall** in that room and press the block: this now works for everyone.

### The Cursed Abbey
The way to the demon in the **Abbey of Saint Admus** is behind a hidden door. Wait near it for 30 seconds.

### The Dead God
The book it begins with is behind a hidden door in **Kleyou tomb**, and the lever is behind one in the **Forgotten Temple**. Wait near each for 30 seconds.

### The Lost Kingdom
- The maze of Lamth and the **Sunken Citadel** have hidden doors and levers on the way. Wait near each for 30 seconds.
- If King M'dmoo is dead, the quest now ends in the journal. It stayed open forever before.

### The Mathrisian Codex
The carving near the petrified skeleton at **Ashen Cape** needed Intellect 3, and nothing else leads to the book. Everyone can read it now.

### The Prodigal Daughter
All of this is in **Deepburrow Cave**:
- If you ran from the weakened Undermother, she is there again, with Zuz'sare if she was helping you.
- If Zuz'sare died too early, go to the Undermother: the quest goes on.
- If the Undermother died too early, the quest now ends.
- Killing the Undermother at full strength counts for its achievement, also before the quest.

### The Princess of the Sea
Elleira's true shape appeared only right after her last word. If it is missing, go back to her place on the **Steel Coast**.

### The Shards of Fate
After the twelfth shard, nobody seemed to come. Tremadan's image is now in the **Tower of Tremadan** at once.

### The Snake Gang
- If you left the Snake's hideout in **Kurgua Cave** during the fight, it never opened again. The gate opens again now.
- Her Serpentine Necklace was the only proof. If you left it behind, her death is enough for the Chancellor in **Golden Cove**.
- If the Chancellor is dead too, the quest now ends in the journal.
- The **Golden Cove Bank** stayed shut after the robbery with a ruby key inside. It is open again until you have opened that chest. The chest is behind a hidden door.

### The World is a Stage
- If the play in **New Anthur Bay** did not start properly, Cordelia only said "Hello there!" forever. Stand near her at the stage and the play begins again.
- If you killed the Manticore on **A Small Islet** before talking to Laertes, the quest stopped. It now goes on.

### Where is Amarisa?
- Her cell on the **Upper Deck** of the Ark is behind a hidden door. Wait near it for 30 seconds.
- If she was missing in the cell or at the **Reactor**, or her talk did not open, go there and wait a few seconds.

### Irazur Tomb (no quest needed)
The gas room could not be opened from inside without Awareness 2 or Adaon. Look at the **statue** in the room and use the small lever: this now works for everyone.

## The seven ruby keys
The tombs of the Iron Kings in the **Mercian Royal Crypt** need seven keys, and each exists only once.

**If a key can no longer be had, it lies with a body right next to its own gate in the crypt.**

| Key | Where it normally is | When it lies at its gate instead |
| --- | --- | --- |
| 1 | Golden Cove Bank, in the chest behind a hidden door | You killed the Snake, so the bank never opens for you |
| 2 | Reward in Honor among Thieves | You killed Rolf Ehrar before he could give it to you |
| 3 | Abbey of Saint Admus, in a chest behind a hidden door | You opened the chest and left the key |
| 4 | Greyrune Manor in Icemist | Greyrune no longer comes, because you are far in The Ark of Lothasan, or you left the key in its chest |
| 5 | Desecrated Ruins, in a sarcophagus | Captain Torden is dead before Lady of the Night began, or you left the key |
| 6 | The Royal Crypt itself, in a chest behind a hidden door | You opened the chest and left the key |
| 7 | Forbidden Pit, with a body | You left the key with the body |

## Hidden doors
Stay within about ten steps of these for 30 seconds and they are found, at any Awareness. All other hidden doors work as in the original game.

| Place | What is behind | Quest |
| --- | --- | --- |
| Abbey of Saint Admus (2) | the demon; ruby key 3 | The Cursed Abbey |
| Ark of Lothasan, first deck | the red key card | The Ark of Lothasan |
| Ark of Lothasan, Upper Deck (2) | the password and the Control Module; Amarisa's cell | The Ark of Lothasan, Where is Amarisa? |
| Askatir Mine | the book *The Oppalan Frontier* | |
| Azagul tomb | an idol | The Collectionist |
| Castle Bluerock | the strange statue | Ancient Verses |
| Castle Storme | the only way on | Call of the Blood |
| Cave of Echoes | *My Little Vorator, by Terezza* | |
| Desecrated Ruins (3) | the heart; ruby key 5 | Lady of the Night |
| Forgotten Temple | the lever | The Dead God |
| Forsaken Fortress | Hidalix | Cold Trail |
| Golden Cove Bank | ruby key 1 | The Snake Gang |
| Haunted Galleries (2) | the way down to the City of the Ancients | Like Father, Like Son; A Hard Bargainer |
| Icemist Underlevels | the way on | Sewer of Horrors |
| Irazur Tomb (2) | the Tolassian Embalming Codex | Secrets of the Dead |
| Kleyou tomb | the book the quest begins with | The Dead God |
| Maze of Lamth, level 1 (3) and level 2 (2) | the way through, and an orb | The Lost Kingdom |
| Mercian Royal Crypt (3) | the Ancient Quill Pen; ruby key 6 | Mightier than the Sword |
| New Garand Sewers | the Imperial Copper Penny | |
| Sewer of Horrors | the way on | Sewer of Horrors |
| Sunken Citadel (9) | the levers | The Lost Kingdom |
| Temple of the Sleepers (2) | the way on | Temple of the Sleepers |
| The Grey Library (2) | the way on | Lost in a Good Book |
| The Undergrove | the way on | Path of the Deer |

## Left as the game intends
- Attacking a quest giver yourself can still end their quest.
- Some answers still need an attribute when there is another way to go on, for example paying or fighting.
- The last choice in The Dead God still needs Intellect 3.
