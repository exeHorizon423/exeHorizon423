# BedrockBridge

A Paper plugin (Minecraft 26.x) that sets up **Bedrock <-> Java crossplay** for you.
Drop in one jar, start the server, restart once. No manual downloads, no config editing.

On start it downloads (and later updates) these plugins, verifying every file's checksum:

| Plugin | Why |
|---|---|
| [Geyser](https://geysermc.org) | Lets Bedrock players (phone, console, Windows) join your Java server |
| [Floodgate](https://geysermc.org) | Bedrock players join **without a Java account** |
| [ViaVersion](https://modrinth.com/plugin/viaversion) | Lets the newer client version Geyser uses join an older Paper server |

It also sets Geyser's `auth-type` to `floodgate` (a backup of the original config is kept).
Plugins you installed yourself are never touched.

## Install

1. Download `BedrockBridge-*.jar` from [Releases](https://github.com/exeHorizon423/exeHorizon423/releases).
2. Put it in your server's `plugins/` folder and start the server.
3. Watch the console: it downloads the plugins. **Restart the server once.**
4. After the restart, Geyser creates its config. Restart once more (or run `/bedrockbridge tune`, then restart) so the Floodgate setting applies.
5. Bedrock players join with your server address and port `19132` (UDP).

Needs: Paper 26.1+ (built against 26.4.1), Java 25, and a server that can reach the internet on first start.

## Commands (permission `bedrockbridge.admin`, default: ops)

- `/bedrockbridge status` - what is installed and running
- `/bedrockbridge update` - check for newer versions now (they apply on the next restart)
- `/bedrockbridge tune` - re-apply the Geyser config tweaks
- `/bedrockbridge reload` - reload `config.yml`

## Notes

- Which Bedrock versions can join is decided by **Geyser**, not by this plugin. Geyser only supports the newest Bedrock releases; older Bedrock clients must update their game.
- Bedrock players still sign in to their own Xbox/Microsoft profile inside the Bedrock game. Floodgate only removes the need for a *Java Edition* account.
- Open UDP port `19132` (or enable `geyser-tuning.clone-java-port` to reuse the Java port).

---

## বাংলায় (সংক্ষেপে)

জারটা `plugins/` ফোল্ডারে রেখে সার্ভার চালান। প্লাগইন নিজেই Geyser, Floodgate ও ViaVersion ডাউনলোড করবে। তারপর **একবার সার্ভার রিস্টার্ট** করুন। Geyser-এর কনফিগ তৈরি হওয়ার পর আরেকবার রিস্টার্ট দিলে Floodgate সেটিং কাজ করবে। Bedrock প্লেয়াররা সার্ভারের IP ও পোর্ট `19132` দিয়ে জয়েন করবে, তাদের Java অ্যাকাউন্ট লাগবে না।

## License

MIT
