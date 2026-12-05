package com.example.game

import com.example.data.HeroClass
import com.example.data.MapZone
import com.example.data.SaveSlot

enum class PortraitKind {
    HERO,
    ELDER_ROWAN,
    BLACKSMITH_GARETH,
    INNKEEPER_MIRA,
    THORN_TREANT,
    DREAD_MALAKOR,
    LORE_STONE
}

enum class PortraitMood(val badgeLabel: String) {
    CALM("Calm"),
    DETERMINED("Determined"),
    WORRIED("Urgent"),
    MYSTERIOUS("Ancient"),
    MENACING("Hostile"),
    TRIUMPHANT("Triumph")
}

data class CutsceneBeat(
    val speaker: String,
    val roleTitle: String,
    val portrait: PortraitKind,
    val mood: PortraitMood,
    val text: String
)

enum class DialogueActionKind {
    OPEN_FORGE,
    INN_REST,
    OPEN_JOURNAL,
    TALK_RUMORS
}

data class DialogueChoice(
    val label: String,
    val action: DialogueActionKind,
    val isPrimary: Boolean = false
)

data class NpcConversation(
    val beats: List<CutsceneBeat>,
    val choices: List<DialogueChoice> = emptyList()
)

data class CutsceneScript(
    val id: String,
    val chapterNumber: Int,
    val chapterTitle: String? = null,
    val chapterSubtitle: String? = null,
    val beats: List<CutsceneBeat>
)

data class LoreEntry(
    val id: String,
    val title: String,
    val zone: MapZone,
    val tabletX: Int,
    val tabletY: Int,
    val summary: String,
    val inscription: String
)

data class StoryMilestone(
    val id: String,
    val label: String,
    val isCompleted: (SaveSlot) -> Boolean
)

data class ChapterInfo(
    val number: Int,
    val title: String,
    val synopsis: String,
    val objectives: List<StoryMilestone>
)

object StoryCatalog {

    const val CUTSCENE_PROLOGUE = "cutscene_prologue"
    const val CUTSCENE_ENTER_WOODS = "cutscene_enter_woods"
    const val CUTSCENE_PRE_TREANT = "cutscene_pre_treant"
    const val CUTSCENE_POST_TREANT = "cutscene_post_treant"
    const val CUTSCENE_ENTER_CRYPT = "cutscene_enter_crypt"
    const val CUTSCENE_PRE_MALAKOR = "cutscene_pre_malakor"
    const val CUTSCENE_FINALE = "cutscene_finale"

    val loreEntries: List<LoreEntry> = listOf(
        LoreEntry(
            id = "lore_aether_crown",
            title = "Chronicle of the Aether Crown",
            zone = MapZone.OAKHAVEN_VILLAGE,
            tabletX = 11,
            tabletY = 9,
            summary = "Carved beside Oakhaven Plaza's stone rune medallion.",
            inscription = "Three centuries past, the First Dawn Forgers bound falling Starstone into a golden Crown, raising three Seals to shield Pixel Vale from the Abyssal Wyrms."
        ),
        LoreEntry(
            id = "lore_oakhaven_founders",
            title = "Oakhaven Hearthstone",
            zone = MapZone.OAKHAVEN_VILLAGE,
            tabletX = 13,
            tabletY = 14,
            summary = "Standing along Oakhaven's southern canopy overlook.",
            inscription = "Founded where river mana meets the forest roots, Oakhaven's Lantern Well draws calm light from the Canopy—sheltering townsfolk when northern storms awaken."
        ),
        LoreEntry(
            id = "lore_heartwood_pact",
            title = "The Heartwood Pact",
            zone = MapZone.WHISPERING_WOODS,
            tabletX = 3,
            tabletY = 8,
            summary = "Moss-covered obelisk along the western Whispering Woods trail.",
            inscription = "Long before iron blades were tempered, the Elder Thorn Treant swore to tend the northern Canopy—never to bar a traveler unless tainted by crimson malice."
        ),
        LoreEntry(
            id = "lore_sunfire_knights",
            title = "Order of the Spellblade",
            zone = MapZone.WHISPERING_WOODS,
            tabletX = 12,
            tabletY = 6,
            summary = "Carved stone lantern beside the northern forest clearing.",
            inscription = "Only warriors who wove both steel and flame could pierce an Abyssal Wyrm's obsidian scales. Their dual arts endure in every hero who evolves through battle."
        ),
        LoreEntry(
            id = "lore_wyrm_seal",
            title = "Epitaph of Crimson Wyrm Malakor",
            zone = MapZone.OBSIDIAN_CRYPT,
            tabletX = 9,
            tabletY = 11,
            summary = "Glowing cyan rune plinth at the Sanctuary's central span.",
            inscription = "Here slumbers Malakor, Sovereign of Ash. When the forest seal falls silent, beware his Dread Flame—raise an Aegis Guard before the third beat strikes."
        )
    )

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(
            number = 1,
            title = "Chapter I: Shadows Over Oakhaven",
            synopsis = "A crimson tremor fractured the Aether Crown above Oakhaven. Gather supplies, consult Elder Rowan, and prepare to cross the northern gate.",
            objectives = listOf(
                StoryMilestone("ms_awakening", "Witness the tremor at Oakhaven Village") {
                    CUTSCENE_PROLOGUE in it.seenCutscenes || it.questStage >= 1L
                },
                StoryMilestone("ms_elder", "Receive Elder Rowan's briefing at Lantern Square") {
                    it.questStage >= 1L
                },
                StoryMilestone("ms_village_lore", "Inspect a Rune Tablet in Oakhaven Village") {
                    "lore_aether_crown" in it.discoveredLore || "lore_oakhaven_founders" in it.discoveredLore
                }
            )
        ),
        ChapterInfo(
            number = 2,
            title = "Chapter II: The Blighted Canopy",
            synopsis = "Dark embers from the shattered seal have corrupted Whispering Woods. Seek the Elder Thorn Treant beyond the rope bridge and break the curse.",
            objectives = listOf(
                StoryMilestone("ms_enter_woods", "Cross Oakhaven Gate into Whispering Woods") {
                    CUTSCENE_ENTER_WOODS in it.seenCutscenes || it.mapId == MapZone.WHISPERING_WOODS.id || it.questStage >= 2L
                },
                StoryMilestone("ms_woods_lore", "Uncover ancient Canopy lore in Whispering Woods") {
                    "lore_heartwood_pact" in it.discoveredLore || "lore_sunfire_knights" in it.discoveredLore
                },
                StoryMilestone("ms_treant", "Purify the Elder Thorn Treant to unseal the Crypt") {
                    "boss_thorn_treant" in it.defeatedBosses
                }
            )
        ),
        ChapterInfo(
            number = 3,
            title = "Chapter III: Echoes of the Sanctuary",
            synopsis = "With the thorny seal lifted, descend into Obsidian Crypt—ancient fortress of the Sunfire Knights—and confront Crimson Wyrm Malakor.",
            objectives = listOf(
                StoryMilestone("ms_enter_crypt", "Enter the Obsidian Sanctuary") {
                    CUTSCENE_ENTER_CRYPT in it.seenCutscenes || it.mapId == MapZone.OBSIDIAN_CRYPT.id || it.questStage >= 3L
                },
                StoryMilestone("ms_crypt_gear", "Recover relic supplies hidden in the Crypt vaults") {
                    "crypt_chest_1" in it.openedChests || "crypt_chest_2" in it.openedChests
                },
                StoryMilestone("ms_malakor", "Vanquish Crimson Wyrm Malakor at the Northern Altar") {
                    "boss_dread_malakor" in it.defeatedBosses
                }
            )
        ),
        ChapterInfo(
            number = 4,
            title = "Chapter IV: Dawn of the Celestial Vale",
            synopsis = "Malakor's embers have faded and the Aether Crown shines once more. Celebrate with Oakhaven's townsfolk and complete your class evolution.",
            objectives = listOf(
                StoryMilestone("ms_crown_restored", "Restore peace to Pixel Vale") {
                    "boss_dread_malakor" in it.defeatedBosses
                },
                StoryMilestone("ms_all_lore", "Archive all 5 ancient Rune Lore Tablets") {
                    it.discoveredLore.size >= loreEntries.size
                },
                StoryMilestone("ms_evolve_apex", "Reach Tier 3 Celestial Class Evolution") {
                    it.classTier >= 3L
                }
            )
        )
    )

    fun currentChapter(slot: SaveSlot): ChapterInfo {
        return when {
            "boss_dread_malakor" in slot.defeatedBosses || slot.questStage >= 3L -> chapters[3]
            "boss_thorn_treant" in slot.defeatedBosses || slot.questStage >= 2L -> chapters[2]
            CUTSCENE_ENTER_WOODS in slot.seenCutscenes || slot.mapId == MapZone.WHISPERING_WOODS.id -> chapters[1]
            else -> chapters[0]
        }
    }

    fun buildCutscene(id: String, slot: SaveSlot): CutsceneScript? {
        val hero = slot.heroName
        val classTitle = slot.classTitle()
        return when (id) {
            CUTSCENE_PROLOGUE -> CutsceneScript(
                id = CUTSCENE_PROLOGUE,
                chapterNumber = 1,
                chapterTitle = "CHAPTER I",
                chapterSubtitle = "Shadows Over Oakhaven",
                beats = listOf(
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Keeper of the Lantern Well",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.WORRIED,
                        text = "Did you feel that tremor, $hero? Crimson sparks just fell across the northern ridge—the Aether Crown has fractured!"
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.DETERMINED,
                        text = "The woods beyond the gate turned restless in an instant. Something deep beneath the Canopy is stirring."
                    ),
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Keeper of the Lantern Well",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.MYSTERIOUS,
                        text = "Three ancient seals bind Crimson Wyrm Malakor beneath the Obsidian Crypt. If the forest seal falls, Oakhaven will burn."
                    ),
                    CutsceneBeat(
                        speaker = "Innkeeper Mira",
                        roleTitle = "Oakhaven Hearth Inn",
                        portrait = PortraitKind.INNKEEPER_MIRA,
                        mood = PortraitMood.WORRIED,
                        text = "Travelers fleeing the rope bridge said a thorny colossus blocks the path! Gear up at Gareth's Forge before marching north."
                    ),
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Keeper of the Lantern Well",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.CALM,
                        text = "Speak with me beside the Lantern Well when you are ready, and read the stone tablets to learn our Vale's history."
                    )
                )
            )

            CUTSCENE_ENTER_WOODS -> CutsceneScript(
                id = CUTSCENE_ENTER_WOODS,
                chapterNumber = 2,
                chapterTitle = "CHAPTER II",
                chapterSubtitle = "The Blighted Canopy",
                beats = listOf(
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.MYSTERIOUS,
                        text = "Ash drifts between the pine boughs... Even the Spirit Slimes are agitated by dark mana leaking from the shrine."
                    ),
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Aether Whisper",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.CALM,
                        text = "Stay sharp beyond the suspension bridge, $hero. Ancient tablets along the trail hold clues to the Treant guardian's curse."
                    )
                )
            )

            CUTSCENE_PRE_TREANT -> CutsceneScript(
                id = CUTSCENE_PRE_TREANT,
                chapterNumber = 2,
                beats = listOf(
                    CutsceneBeat(
                        speaker = "Elder Thorn Treant",
                        roleTitle = "Blighted Forest Guardian",
                        portrait = PortraitKind.THORN_TREANT,
                        mood = PortraitMood.MENACING,
                        text = "GROOAAHH... WHO TREADS UPON THE SACRED HEARTWOOD...?"
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.WORRIED,
                        text = "Look closely—a jagged crimson shard is buried inside its bark! Malakor's malice has driven the guardian mad!"
                    ),
                    CutsceneBeat(
                        speaker = "Elder Thorn Treant",
                        roleTitle = "Blighted Forest Guardian",
                        portrait = PortraitKind.THORN_TREANT,
                        mood = PortraitMood.MENACING,
                        text = "THE SEAL SHALL NOT BE CROSSED! TURN TO ASH AND SOIL, MORTAL!"
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.DETERMINED,
                        text = "I won't destroy the forest—I'll burn away that cursed shard! Steel and Crimson Flare, ready!"
                    )
                )
            )

            CUTSCENE_POST_TREANT -> CutsceneScript(
                id = CUTSCENE_POST_TREANT,
                chapterNumber = 2,
                beats = listOf(
                    CutsceneBeat(
                        speaker = "Elder Thorn Treant",
                        roleTitle = "Purified Guardian",
                        portrait = PortraitKind.THORN_TREANT,
                        mood = PortraitMood.CALM,
                        text = "...The burning thorn releases its grip. Forgive my wrath, $hero. My roots shall part before the Obsidian Gate."
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.TRIUMPHANT,
                        text = "The woods can breathe again. One seal remains—I'm heading into the Obsidian Sanctuary!"
                    ),
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Aether Whisper",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.WORRIED,
                        text = "Well struck! Rest at the campfire if you must—Malakor's cursed knights guard the vaults below."
                    )
                )
            )

            CUTSCENE_ENTER_CRYPT -> CutsceneScript(
                id = CUTSCENE_ENTER_CRYPT,
                chapterNumber = 3,
                chapterTitle = "CHAPTER III",
                chapterSubtitle = "Echoes of the Sanctuary",
                beats = listOf(
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.MYSTERIOUS,
                        text = "Obsidian pillars etched with Sunfire runes... Centuries ago, the First Order fought right inside these halls."
                    ),
                    CutsceneBeat(
                        speaker = "Crimson Wyrm Malakor",
                        roleTitle = "Voice From the Altar",
                        portrait = PortraitKind.DREAD_MALAKOR,
                        mood = PortraitMood.MENACING,
                        text = "A daring spark descends into my tomb... Bring your $classTitle steel, child of Oakhaven. Let us test its gleam!"
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.DETERMINED,
                        text = "Check the vaults for relics and read the Sanctuary epitaph—then straight to the northern altar!"
                    )
                )
            )

            CUTSCENE_PRE_MALAKOR -> CutsceneScript(
                id = CUTSCENE_PRE_MALAKOR,
                chapterNumber = 3,
                beats = listOf(
                    CutsceneBeat(
                        speaker = "Crimson Wyrm Malakor",
                        roleTitle = "Sovereign of Ash",
                        portrait = PortraitKind.DREAD_MALAKOR,
                        mood = PortraitMood.MENACING,
                        text = "Three hundred winters chained beneath stone and rune—and one fracture in the Crown sets my furnace blazing anew!"
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.DETERMINED,
                        text = "You poisoned the Canopy and haunted Pixel Vale for too long. By blade and starlight, I will reforge the seal!"
                    ),
                    CutsceneBeat(
                        speaker = "Crimson Wyrm Malakor",
                        roleTitle = "Sovereign of Ash",
                        portrait = PortraitKind.DREAD_MALAKOR,
                        mood = PortraitMood.MENACING,
                        text = "Bold words for a mortal! Witness the Dread Flame that once scorched the Sunfire Citadel!"
                    )
                )
            )

            CUTSCENE_FINALE -> CutsceneScript(
                id = CUTSCENE_FINALE,
                chapterNumber = 4,
                chapterTitle = "CHAPTER IV",
                chapterSubtitle = "Dawn of the Celestial Vale",
                beats = listOf(
                    CutsceneBeat(
                        speaker = "Crimson Wyrm Malakor",
                        roleTitle = "Vanquished Wyrm",
                        portrait = PortraitKind.DREAD_MALAKOR,
                        mood = PortraitMood.WORRIED,
                        text = "No... the Starstone answers your spirit...? Even my embers kneel before the Crown's true light..."
                    ),
                    CutsceneBeat(
                        speaker = hero,
                        roleTitle = classTitle,
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.TRIUMPHANT,
                        text = "The Aether Crown mends in golden light—and the dark storm over Oakhaven is finally breaking!"
                    ),
                    CutsceneBeat(
                        speaker = "Elder Rowan",
                        roleTitle = "Keeper of the Lantern Well",
                        portrait = PortraitKind.ELDER_ROWAN,
                        mood = PortraitMood.TRIUMPHANT,
                        text = "You did it, $hero! Return to Oakhaven anytime—villagers sing of the $classTitle who saved the Vale!"
                    )
                )
            )

            else -> null
        }
    }

    fun npcStoryQuote(role: NpcRole, slot: SaveSlot): String {
        val stage = slot.questStage.toInt()
        return when (role) {
            NpcRole.BLACKSMITH -> when (stage) {
                0 -> "Gareth: \"Even the anvil's iron hums since the Crown cracked. Grab a sharp blade or staff before heading north!\""
                1 -> "Gareth: \"The woods are thick with blighted beasts—Gale gear and Sapphire staves will help you survive the Treant!\""
                2 -> "Gareth: \"You unsealed the Crypt! Look at my Citadel & Astral relics before facing Crimson Wyrm Malakor.\""
                else -> "Gareth: \"Hah! A true legend of Oakhaven walks into my forge! Let's temper your gear to perfection.\""
            }
            NpcRole.INNKEEPER -> when (stage) {
                0 -> "Mira: \"Rest well, ${slot.heroName}. Folks say strange lights flicker past the northern gate—stay safe out there.\""
                1 -> "Mira: \"Heard you're braving Whispering Woods! My lantern hearth is always warm whenever you need full HP & MP.\""
                2 -> "Mira: \"The whole village felt the forest seal open! Catch your breath here before challenging Malakor in the Crypt.\""
                else -> "Mira: \"The sky over Oakhaven shines crystal blue again, ${slot.heroName}! Stay as long as you like, hero!\""
            }
            NpcRole.ELDER -> when (stage) {
                0 -> "Monsters stir in Whispering Woods! The crimson tremor cracked the forest seal—defeat the Elder Thorn Treant and take this Potion for the road."
                1 -> "Head north through Oakhaven Gate into Whispering Woods. Remember: Spirit Slimes and the Thorn Treant burn swiftly under Crimson Flare!"
                2 -> "You purified the Thorn Treant! Descend into the Obsidian Sanctuary and guard with Aegis whenever Malakor gathers Dread Flame."
                else -> "Legend of Pixel Vale! You restored the Aether Crown as a master ${slot.classTitle()}—peace shines over Oakhaven once more!"
            }
        }
    }

    fun buildNpcConversation(role: NpcRole, slot: SaveSlot): NpcConversation {
        val hero = slot.heroName
        val classTitle = slot.classTitle()
        val stage = slot.questStage.toInt()
        val cls = slot.heroClassEnum()

        return when (role) {
            NpcRole.ELDER -> {
                val (npcGreet, heroReply, npcFollow) = when (stage) {
                    0 -> Triple(
                        "Good timing, $hero. Since the Aether Crown trembled, Spirit Slimes and Shadow Imps have been creeping close to the northern gate.",
                        "I saw the red sparks above the ridge, Elder. Tell me what lies beyond Oakhaven Gate—I'll hold the line.",
                        "Take this Potion for the road! Cross into Whispering Woods, defeat the blighted Elder Thorn Treant, and keep your Quest Journal close."
                    )
                    1 -> Triple(
                        "Still standing strong, $hero? Reports say the Elder Thorn Treant's thorny barrier guards the northern crypt entrance.",
                        "Patrolling monsters lurk in the clearings and tall grass, so I'm sharpening my $classTitle arts before challenging it.",
                        "Wise plan. Spirit Slimes and the Thorn Treant crumble rapidly under Crimson Flare—and don't forget to inspect stone Rune Tablets!"
                    )
                    2 -> Triple(
                        "The valley wind calmed the instant you purified the Thorn Treant! Only the final seal inside Obsidian Crypt remains.",
                        "Malakor's voice echoed as soon as I stepped into the Sanctuary. This battle will decide Pixel Vale's fate.",
                        "Remember the First Order's rule: whenever Malakor gathers Dread Flame, raise Guard to halve the blast and build MP for your counterattack."
                    )
                    else -> Triple(
                        "Welcome back, Champion $hero! The Lantern Well glows brighter than it has in three centuries.",
                        "All of Oakhaven came together to endure the storm. Now I'm perfecting my $classTitle mastery and archiving our Vale's lost lore.",
                        "A true legend! Open your Quest Journal anytime to check remaining Rune Lore Tablets or your Tier 3 Celestial evolution."
                    )
                }
                NpcConversation(
                    beats = listOf(
                        CutsceneBeat("Elder Rowan", "Keeper of the Lantern Well", PortraitKind.ELDER_ROWAN, if (stage < 3) PortraitMood.WORRIED else PortraitMood.TRIUMPHANT, npcGreet),
                        CutsceneBeat(hero, classTitle, PortraitKind.HERO, if (stage < 3) PortraitMood.DETERMINED else PortraitMood.TRIUMPHANT, heroReply),
                        CutsceneBeat("Elder Rowan", "Keeper of the Lantern Well", PortraitKind.ELDER_ROWAN, PortraitMood.CALM, npcFollow)
                    ),
                    choices = listOf(
                        DialogueChoice("Open Quest Journal", DialogueActionKind.OPEN_JOURNAL, isPrimary = true),
                        DialogueChoice("Vale Lore & Hints", DialogueActionKind.TALK_RUMORS)
                    )
                )
            }

            NpcRole.BLACKSMITH -> {
                val styleTip = when (cls) {
                    HeroClass.BLADE_VANGUARD -> "heavy knight blades and gleaming shield-plate"
                    HeroClass.ARCANE_WEAVER -> "runic staves tuned for surging mana"
                    HeroClass.SPELLBLADE -> "balanced enchanted edges for steel-and-flare combos"
                }
                val (npcGreet, heroReply) = when (stage) {
                    0 -> "Ho there, $hero! My anvil's been singing overtime since the Crown cracked—I've got $styleTip ready." to
                        "I'm heading past Oakhaven Gate soon, Gareth. Let's see what will give me an edge outside the safe walls."
                    1 -> "Back from the woods in one piece, $hero? Monsters out there hit harder than village training dummies!" to
                        "Those roaming beasts in Whispering Woods taught me not to skimp on armor. Anything stronger on the rack?"
                    2 -> "Unbelievable—you lifted the Treant's thorny seal! Now you're marching against Malakor himself, aren't you?" to
                        "My $classTitle skills are ready, Gareth, but obsidian scales demand top-tier steel and wards."
                    else -> "Aha, the hero of Oakhaven graces my humble forge! Need a blade honed or a relic polished, $hero?" to
                        "Even after Malakor fell, a warrior never lets their gear rust. Show me your finest masterwork!"
                }
                NpcConversation(
                    beats = listOf(
                        CutsceneBeat("Blacksmith Gareth", "Oakhaven Forge Master", PortraitKind.BLACKSMITH_GARETH, PortraitMood.DETERMINED, npcGreet),
                        CutsceneBeat(hero, classTitle, PortraitKind.HERO, PortraitMood.CALM, heroReply),
                        CutsceneBeat("Blacksmith Gareth", "Oakhaven Forge Master", PortraitKind.BLACKSMITH_GARETH, PortraitMood.TRIUMPHANT, "Step right up to the rack—I stock Potions, Ethers, swords, staves, and armor!")
                    ),
                    choices = listOf(
                        DialogueChoice("Browse Forge & Gear", DialogueActionKind.OPEN_FORGE, isPrimary = true),
                        DialogueChoice("Ask About Rumors", DialogueActionKind.TALK_RUMORS)
                    )
                )
            }

            NpcRole.INNKEEPER -> {
                val (npcGreet, heroReply) = when (stage) {
                    0 -> "Welcome to the Hearth Inn, $hero! Oakhaven is still safe and peaceful, though travelers look awfully rattled lately." to
                        "I'm preparing to scout Whispering Woods, Mira. Knowing there's a warm lantern waiting here helps a lot."
                    1 -> "Oh thank goodness you're back, $hero! You look dusty from the Whispering Woods trail—want a hot meal?" to
                        "Fighting patrols out in the tall grass drains HP and MP fast. How is everyone in town holding up?"
                    2 -> "The whole town felt the northern barrier shatter! Heading down into the Obsidian Crypt takes real courage, $hero." to
                        "I won't back down now, Mira. Give me a quick breather and I'll finish what the Sunfire Knights started."
                    else -> "Look at that clear blue sky, $hero! Everyone at the Inn raises a cup to our favorite $classTitle tonight!" to
                        "It feels amazing to see Oakhaven smiling again. Still, a hero always appreciates a cozy hearth!"
                }
                NpcConversation(
                    beats = listOf(
                        CutsceneBeat("Innkeeper Mira", "Oakhaven Hearth Inn", PortraitKind.INNKEEPER_MIRA, if (stage == 2) PortraitMood.WORRIED else PortraitMood.CALM, npcGreet),
                        CutsceneBeat(hero, classTitle, PortraitKind.HERO, if (stage >= 3) PortraitMood.TRIUMPHANT else PortraitMood.CALM, heroReply),
                        CutsceneBeat("Innkeeper Mira", "Oakhaven Hearth Inn", PortraitKind.INNKEEPER_MIRA, PortraitMood.TRIUMPHANT, "Rest at my hearth anytime to restore full HP & MP and record your journey safely!")
                    ),
                    choices = listOf(
                        DialogueChoice("Rest & Save (Full HP/MP)", DialogueActionKind.INN_REST, isPrimary = true),
                        DialogueChoice("Village News", DialogueActionKind.TALK_RUMORS)
                    )
                )
            }
        }
    }

    fun buildNpcRumorFollowup(role: NpcRole, slot: SaveSlot): NpcConversation {
        val hero = slot.heroName
        val classTitle = slot.classTitle()
        return when (role) {
            NpcRole.ELDER -> NpcConversation(
                beats = listOf(
                    CutsceneBeat(hero, classTitle, PortraitKind.HERO, PortraitMood.MYSTERIOUS, "Elder Rowan, how do the Rune Lore Tablets connect to class evolution?"),
                    CutsceneBeat("Elder Rowan", "Keeper of the Lantern Well", PortraitKind.ELDER_ROWAN, PortraitMood.MYSTERIOUS, "Five Rune Tablets hold the memory of the First Order across Oakhaven, the Woods, and the Crypt. Seek them—and evolve your class at 80 and 240 Total EXP!")
                ),
                choices = listOf(
                    DialogueChoice("Open Quest Journal", DialogueActionKind.OPEN_JOURNAL, isPrimary = true)
                )
            )
            NpcRole.BLACKSMITH -> NpcConversation(
                beats = listOf(
                    CutsceneBeat(hero, classTitle, PortraitKind.HERO, PortraitMood.CALM, "Gareth, heard anything useful about the monsters roaming beyond the bridge?"),
                    CutsceneBeat("Blacksmith Gareth", "Oakhaven Forge Master", PortraitKind.BLACKSMITH_GARETH, PortraitMood.DETERMINED, "Stick to dirt roads if you want fewer ambushes, watch patrolling monsters before they spot you, and pack Ethers so your elemental skills never run dry!")
                ),
                choices = listOf(
                    DialogueChoice("Browse Forge & Gear", DialogueActionKind.OPEN_FORGE, isPrimary = true)
                )
            )
            NpcRole.INNKEEPER -> NpcConversation(
                beats = listOf(
                    CutsceneBeat(hero, classTitle, PortraitKind.HERO, PortraitMood.CALM, "Any news from travelers passing through Oakhaven Square, Mira?"),
                    CutsceneBeat("Innkeeper Mira", "Oakhaven Hearth Inn", PortraitKind.INNKEEPER_MIRA, PortraitMood.CALM, "Scouts spotted chests tucked beside the western pines in Whispering Woods and inside the Crypt vaults—plus a warm campfire rests near the center of each zone!")
                ),
                choices = listOf(
                    DialogueChoice("Rest & Save (Full HP/MP)", DialogueActionKind.INN_REST, isPrimary = true)
                )
            )
        }
    }
}
