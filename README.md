# Impling Loot Guard

Prevents accidentally eating, drinking, or equipping loot from impling jars

## How it works

- Tracks inventory slots filled by looting impling jars (including multiple jars opened in a single tick).
- Blocks left click `Wear`, `Wield`, `Equip`, `Eat`, `Drink`, `Use`, and `Clean` on guarded loot.
- Right click actions, Shift-click `Drop`, and banking continue to work normally.
- Clue scrolls and scroll boxes remain left clickable by default, with an option to guard them as well.
- Guarded slots clear automatically when banked, dropped, consumed, or used via right click, and follow items dragged to another slot.

## Configuration

- **Wear / Wield / Equip:** Block left click Wear, Wield, and Equip on loot from impling jars (on by default).
- **Eat:** Block left click Eat on food looted from impling jars (on by default).
- **Drink:** Block left click Drink on potions and drinks looted from impling jars (on by default).
- **Use:** Block left click Use on looted items and emptied jars so accidental clicks don't enter `Use ->` mode (on by default).
- **Clean:** Block left click Clean on grimy herbs looted from impling jars (on by default).
- **Clue scrolls & boxes:** Block left click Read on clue scrolls and Open on scroll boxes from impling jars (off by default).
- **Hover text:** Show `"Guarded"` (default) or blank hover text on guarded items.
- **Show guarded overlay / Overlay color:** Optional translucent tint on guarded inventory slots.
