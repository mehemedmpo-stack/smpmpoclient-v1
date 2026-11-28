# SmpMPO Client

Two parts, deployed separately:

- **`fabric-mod/`** - the actual Minecraft client mod players install.
  See `fabric-mod/README.md`.
- **`backend/`** - a small web service that powers the "see other SmpMPO
  Client users" and "custom skin" features. See `backend/README.md`.

Build/deploy order: get the backend running and publicly reachable FIRST,
put its URL into the mod's `BackendClient.java`, then build the mod.
