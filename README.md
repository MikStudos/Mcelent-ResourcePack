# MikResourcePack

Paper 1.21.11 plugin for Mcelent. It serves a resource-pack ZIP from the server and asks players to download it on join.

## Setup
1. Build with Java 21 and Maven, or run the GitHub Actions workflow and download its artifact.
2. Install the JAR in the server plugins folder and start once.
3. Put the real ZIP at plugins/MikResourcePack/resourcepack.zip.
4. Set http.public-url in config.yml to a publicly reachable URL.
5. Expose TCP port 8123 in the hosting panel and firewall, then restart.

The repository does not yet contain the actual resource-pack ZIP. Until that ZIP is added, the plugin has nothing to send. The ZIP must have pack.mcmeta at its root. If your host cannot expose an extra port, use a public HTTPS file host instead.

The plugin does not change vanilla item textures by itself. Custom models need matching item definitions in the resource pack and matching item metadata in the item-giving plugin.
