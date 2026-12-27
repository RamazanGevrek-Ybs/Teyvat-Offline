# Autoplay button for the card table

`button.lua` puts a button on the card table of the 7.3.0 client. The client has none for this. With a controller it is a hint with the left stick, with the keyboard a text with T that can also be clicked; which one is decided when a game starts. Pressed, it sends `GCGDSChangeCurDeckReq` with deck 7300001 (on) or 7300002 (off), numbers no deck has. The server sends the script when a game starts (`GcgAutoButton`) and writes the state and the language over `?????`.

The names in the script belong to the 7.3.0 client. After a game update they have to be looked up again:

| Name | Meaning |
|---|---|
| `FLLELADOOMN`, `BDOPKIBIMMF` | `GCGDSChangeCurDeckReq` and its deck |
| `JGJPLLGFOCF.NCGDPOGLFBH()` | the client's connection |
| `GABKMCAKNNA` | sends a message |
| `KEY`, 389 and 106 | the numbers `MihoyoHybridInput.GetButtonDown` uses for pressing the left stick and for T |

`build.sh LUAC` compiles it to `src/main/resources/lua/card_autoplay.luac`. It needs a luac 5.3 that writes the client's format: format byte 1, no `size_t` in the header, and long string sizes as 32 bits. `renumber.py` then puts the opcodes into the client's order.
