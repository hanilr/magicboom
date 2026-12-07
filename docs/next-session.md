# Next session: the owner's list (2026-12-07)

The owner asked for these to be written down and done in the next session, when they say "continue".
Branch `m10` (on `m9-fx`) is committed, not merged, not pushed. The owner played it on Fabric for
about 40 minutes before writing this list.

## Owner's words (verbatim)

> buyulu dunya'da koyluleri raid'den kurtardigimizda indirim yapiyorlar mi? player kate keeper'a katilmayi
> reddederse siliniyor evet ama sandiktaki itemler yere dusuyor onlarin da gitmesi lazim. acikdunya da boss
> mekanlari olmali cok nadir en az 3 tane 1 tane koca golem 1 tane ejderha 1 tane de buyulu yaratik kocaman.
> bir de dunya da nadiren buyu kullanicilari da olsun ve bize zarar vermeye calissinlar. okullarda varillerin
> altinda sandiklar acilamiyor o yuzden variller asagida sandiklar yukarida olmali ve icleri guclu olmayan
> rastgele seylerle dolu olmali. okullardaki sandiklarda itemler ciksin cok guclu olmasin tabii guclu olanlar
> sadece boss'larda dusnmeli. iksir icilip mana yenilendiginde de bar dolumu gosterilmeli. buyulu dunyaya ozel
> yaptigimiz itemler ve bloklarla bir seyler yapilabilsin craft'ta bana oneri getir bunun hakkinda.
> zincirleme olayini ekle. emi icin eklenti yaz. altyazi destegini fulle. neforge duzeltmesini merge et.
> bir de yasakli buyulerin ogretilmesini saglayacak okullardan sonra bi gorevde birisiyle tanissin ve orada
> yasakli buyuleri ve nasil kullanilacagini ogrensin.

## State (2026-12-07, evening)

`m9-*` and `m10` are merged into `master` (task 11). Tasks 1-10 are done on branch `m11`, not merged, awaiting
the owner's in-game check. Task 12 remains: the teacher is the Keeper's dark side (owner choice); the story
outline must be approved before it is written.

## Tasks

1. **Raid discount.** Checked: there is none today. `world/VillageRaids.win` gives essence, emeralds, a random
   wand and a totem; `npc/WizardVillagerEntity` offers have no price change. The owner asked as a question, so
   add a discount for the village's rescuers (the answer given: "no, will add").
2. **Rejecting the Keeper.** When the player refuses to join and is removed, the contents of the chests drop on
   the ground. The items must disappear too.
3. **Overworld boss lairs**, very rare, at least three: a giant golem, a dragon, a huge magical creature.
4. **Hostile spellcasters** appear rarely in the world and attack the player.
5. **School storage.** Chests under barrels cannot be opened: barrels go below, chests above. Fill them with
   random, weak loot. Strong items drop only from bosses.
6. **Mana bar** must show the refill when a mana potion is drunk.
7. **Crafting uses** for the Regnum's own items and blocks: **propose ideas to the owner first**, build after a choice.
8. **Chaining** (rune).
9. **EMI plugin.**
10. **Subtitles:** complete them for every mod sound (client log reports missing translations).
11. **Merge the NeoForge fix** (`d0c4171` on `m9-fx`). Ask whether the owner means only this commit or all of
    `m9-*` and `m10`, which they have now partly played.
12. **Forbidden magic teaching:** after the schools, a quest where the player meets someone who teaches the
    forbidden spells and how to use them. Read the existing pact / dark altar / Forbidden Tome design first
    (`docs/world.md`), and agree the story with the owner before writing it.

Unclear, ask first: "player kate keeper'a" (task 2, probably "oyuncu Keeper'a"); who the forbidden teacher is
(task 12); the scope of task 11.
