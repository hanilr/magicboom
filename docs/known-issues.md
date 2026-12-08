# Magic Boom — Known Issues

What is still open. Each line needs the owner, or something outside the repository. How the mod
behaves on purpose, including its accepted limits, is in `systems.md` ("Accepted behaviour").

Remove a line when it is fixed.

---

## Needs a hand in game

- NeoForge: the book screen, the book spells, wands and the wand tables are covered by GameTests but
  have not been tried by hand.
- The trip into the Regnum (hub placement, arrival, `last_portal`): the GameTest server creates no
  datapack dimensions, so it is only checked by hand. The same holds for sleeping there, the dream
  screen and the sky.
- The looks of the creature bodies, the training dummy, the Arcanum banner, the new wood blocks and
  dyed uniforms: nothing tests how they are drawn.

## Needs the owner

- The "turned in" lines of the Ignis, Terra, Aer, Lumen and Umbra masters are still drafts
  (`dialogue.md` section 2).
- Forbidden wands and books (built as builder calls in M8): one `forbidden_wand` (`soul_drain`,
  `curse`, `oblivion`) and one `forbidden_spell_book` with all twelve forbidden spells. Say if other
  sets, more wands or other recipes are wanted.
- The design says one artifact is active at a time. Six artifacts exist and the rule is not enforced.
  Enforce it, or drop it from the design?
- No remote, so CI has never run: `.github/workflows/build.yml` runs once the repository is pushed to
  GitHub.
