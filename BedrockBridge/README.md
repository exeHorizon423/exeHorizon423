# BedrockBridge

A Paper plugin (Minecraft 26.x) that sets up **Bedrock <-> Java crossplay** for you.
Drop in one jar, start the server, restart once. No manual downloads, no config editing.

On first start it sets up these plugins:

| Plugin | Why | How you get it |
|---|---|---|
| [Geyser](https://geysermc.org) | Lets Bedrock players (phone, console, Windows) join your Java server | **Bundled inside this jar** (no download) |
| [Floodgate](https://geysermc.org) | Bedrock players join **without a Java account** | **Bundled inside this jar** (no download) |
| [ViaVersion](https://modrinth.com/plugin/viaversion) | Lets the newer client version Geyser uses join an older Paper server | Downloaded from Modrinth (checksum verified) |

**Credits:** Geyser and Floodgate are made by the [GeyserMC](https://geysermc.org) team and are MIT licensed.
The copies inside this jar are unmodified; see `THIRD_PARTY_NOTICES.md`. A new BedrockBridge release is built
automatically whenever GeyserMC publishes a new Geyser or Floodgate build.

It also sets Geyser's `auth-type` to `floodgate` (a backup of the original config is kept).
Plugins you installed yourself are never touched.

## Install

1. Download `BedrockBridge.jar` from [Releases](https://github.com/exeHorizon423/exeHorizon423/releases).
2. Put it in your server's `plugins/` folder and start the server.
3. Watch the console: it unpacks Geyser and Floodgate and downloads ViaVersion. **Restart the server once.**
4. After the restart, Geyser creates its config. Restart once more (or run `/bedrockbridge tune`, then restart) so the Floodgate setting applies.
5. Bedrock players join with your server address and port `19132` (UDP).

Needs: Paper 26.1+ (built against 26.4.1) and Java 25. The server needs internet only for ViaVersion.

**Updating Geyser/Floodgate:** replace `plugins/BedrockBridge.jar` with the newest release and restart twice (the first start prepares the update, the second applies it).

## Commands (permission `bedrockbridge.admin`, default: ops)

- `/bedrockbridge status` - what is installed and running
- `/bedrockbridge update` - re-check now (a newer ViaVersion, or newer bundled Geyser/Floodgate after you replace BedrockBridge.jar with a newer release; applies on the next restart)
- `/bedrockbridge tune` - re-apply the Geyser config tweaks
- `/bedrockbridge reload` - reload `config.yml`

## Notes

- Which Bedrock versions can join is decided by **Geyser**, not by this plugin. Geyser only supports the newest Bedrock releases; older Bedrock clients must update their game.
- Bedrock players still sign in to their own Xbox/Microsoft profile inside the Bedrock game. Floodgate only removes the need for a *Java Edition* account.
- Open UDP port `19132` (or enable `geyser-tuning.clone-java-port` to reuse the Java port).

---

## বাংলায় (সংক্ষেপে)

জারটা `plugins/` ফোল্ডারে রেখে সার্ভার চালান। Geyser ও Floodgate এই জারের ভেতরেই আছে (GeyserMC-এর কাজ, MIT লাইসেন্স), আলাদা ডাউনলোড লাগবে না। ViaVersion নিজে ডাউনলোড হবে। তারপর **একবার সার্ভার রিস্টার্ট** করুন। Geyser-এর কনফিগ তৈরি হওয়ার পর আরেকবার রিস্টার্ট দিলে Floodgate সেটিং কাজ করবে। Bedrock প্লেয়াররা সার্ভারের IP ও পোর্ট `19132` দিয়ে জয়েন করবে, তাদের Java অ্যাকাউন্ট লাগবে না।

## License

MIT
