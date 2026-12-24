# Changelog for Easy Model Entities 26.4.1

## Note

This change log includes the summarized changes. For the full changelog, please go to
the [GitHub History][history] instead.

### 2.8.0

- Fixed tall block models disappearing on Forge and NeoForge when only their top is on the screen.
- Fixed JEI showing only one spawn item instead of one per model.
- Fixed wings flapping the wrong way when `left_wing` sits on the same side as `left_arm`.
- Fixed the swapped arms and wings of the skybound wanderer example.
- Added `add_ons` to the render profile to combine a base model with parts from other models.
- Added `texture_blends` to the render profile for glowing or translucent textures.
- Added the patchwork traveller example with a gear add-on and a glowing lamp.
- Improved the frame rate with many models, also by merging the textures of a model into one.

### 2.7.0

- Fixed amphibious models drowning when they stay underwater.
- Fixed `movement.step_height` being ignored, so models never stepped higher than 0.6 blocks.
- Fixed name tags and leashes never showing on model entities.
- Fixed shoulder models disappearing after the player changes dimension.
- Fixed a locator, null object or mesh in a model failing the whole model; they are now skipped.
- Fixed a single Molang keyframe dropping its whole clip; only that keyframe is skipped now.
- Fixed a broken shoulder offset in saved data being applied instead of ignored.
- Fixed animated block entities never playing their clips on their own.
- Fixed the `shoulder` clip being reported as a custom clip that only plays by name.
- Changed `smooth` keyframes to play as smooth curves like in Blockbench instead of linear.
- Changed `step` keyframes to hold their own value until the next keyframe, as in Blockbench.
- Changed static entities to play their automatic clips like `idle` and `hurt` on their own.
- Changed the example models to CC BY 4.0: free to use and change, with credit when unchanged.
- Added support for Minecraft 26.4.1.
- Added `give` to hand out the spawn item of a profile, up to 64 at once.
- Added `scale` keyframes and keyframes with separate pre and post values, as in Blockbench.
- Added a warning for `bezier` keyframes, which still play as linear.
- Added `behavior.invulnerable` and `behavior.silent` to the profile.
- Added spawn item tooltip warnings for unknown, invalid and unrenderable profiles.
- Added a German translation.
- Added the acorn trotter and music box examples for all automatic clips and animated blocks.
- Added two idle clips to the shrine example, which never moved.
- Improved `list_profiles` with a colored status and profile IDs that copy on click.

### 2.6.0

- Fixed NeoForge servers crashing when a player without the mod is near an animated model.
- Fixed NeoForge servers crashing when a player without the mod is near a shoulder model.
- Fixed flying aquatic models, like a ray gliding above the water, flopping as if stranded on land.
- Fixed NeoForge reporting the version as 0.0NONE, so other mods could not require a minimum.
- Added `animation get` to show the animation set on an entity or block entity.
- Added `behavior get` to show whether a host entity is frozen.
- Added `profile get` to show the profile of an entity or block entity.
- Added `profile set block` to switch the profile of a placed block entity.
- Added `shoulder offset` to move a single entity on the shoulder, on top of the profile offset.
- Updated the tested NeoForge version to 26.3.0.83, which fixes three network vulnerabilities.

### 2.5.0

- Fixed models playing `fly` instead of `swim` while diving or surfacing.
- Fixed the game tests getting in the way of game tests from other mods.
- Fixed models without a `root` group sinking into the ground; `root` is now optional.
- Fixed `inflate`, `export: false`, inverted cubes and texture paths not matching Blockbench.
- Changed textures to come from the model; render profile `texture` and `textures` override them.
- Changed `swim`, `hurt`, `death` and `sit` clips to play automatically when they apply.
- Changed aquatic models without a `walk` clip to flop on land like fish.
- Changed `behavior set … auto` to keep static models without AI.
- Changed placed block entities to face the player; existing ones keep their direction.
- Added shoulder sitting like a parrot, with its own clip, render profile settings and API.
- Added server API calls for animations, textures, opacity, light level and freezing.
- Added an opt-in interface so commands and the API can control models of other mods.
- Added item sockets and client API calls to render items and find model part positions.
- Added playback speed, a `hold` play mode and weighted clip variants.
- Added double-sided textures, face UV rotation and a scarecrow block entity example.
- Improved warnings and errors for textures and duplicate group names.

### 2.4.0

- Fixed `body_type: static` and `animation.mode: none` ignoring an explicitly played or set clip.
- Added `animation play <target> sequence "<clips>"` to chain up to 16 clips in one run.
- Added `playAnimationSequence` to the client and server API, sending a whole chain as one request.
- Added `emissive` as texture blend, so a slot renders fullbright and keeps its transparency.
  Emissive slots are never backface culled.
- Added hand item rendering to the render options, off unless a mod opts in.
- Added `left_item`, `right_item`, `left_hand` and `right_hand` as recognized model part names.
- Added an automatic item anchor fallback to the arm, head or body when a model has no hand bone.

### 2.3.0

- Changed models rendered by another mod to show the hurt and death overlay, which they never did.
- Changed `texture query` to `texture get`, matching vanilla commands; the old name no longer works.
- Changed the chat feedback of `behavior set` and `texture get` to match the other commands.
- Added a server API call to read the texture override of an entity or block entity.
- Added `display opacity set`, `clear` and `get` to fade a model out at runtime.
- Added `display light set`, `clear` and `get` to give a model its own minimum block light.
- Added opacity and light level as saved, synchronized state, so both survive a reload and relog.
- Added `rendering.opacity` to the render profile as the default a model starts with.
- Added opacity, light level and overlay to the render options and to the server API.

### 2.2.0

- Fixed Forge entity data breaking when other mods register their own data serializers.
- Fixed hurt, flash, and shader overlays being dropped by entity, block entity, and item renderers.
- Fixed offset or rotated models being culled with incorrect visibility bounds.
- Fixed touching faces disappearing from models whose textures can contain transparent pixels.
- Improved EntityCulling compatibility for models with extended bounds.

### 2.1.0

- Fixed models with only numbered clips, like `idle_2`, falling back to the procedural animation.
- Changed the clip limit of a model from 16 to 64, with a warning above 32.
- Changed numbered clips to rotate by default; `animation.variant_mode: none` keeps one clip.
- Changed a numbered variant such as `walk_2` to count as a standard clip, not a custom one.
- Added `texture set`, `clear` and `query` to swap the texture of a single model slot at runtime.
- Added the texture override as saved, synchronized state, so it survives a reload and relog.
- Added a texture option to the render options, so a mod can swap a slot without a command.
- Added `texture blend … translucent` so a half-transparent texture is no longer drawn opaque.
- Added client API calls to list the texture slots of a model and the textures next to a slot.
- Added random clip variants, so `idle`, `idle_2` and `idle_3` take turns each cycle.
- Added `animation play … random "<clips>"` to play one random clip, the same for all players.

### 2.0.1

- Fixed `animation play`, `stop` and `restart` never reaching block entities on screen.
- Fixed the render options for scale and part animation being dropped by custom renderers.
- Added `extractRenderState` and `submit` to the render delegates for manual animations.

### 2.0.0

- Fixed the command auto-completion never offering the UUID of the entity in the crosshair.
- Changed the command auto-completion to drop `@a`, `@p`, `@r` and player names.
- Changed every public signature to use stable API types and enums instead of internal classes.
- Changed the numeric animation states and named clips into the type-safe `EasyModelAnimation`.
- Changed animations into saved, synchronized state, so they survive a reload and relog.
- Changed render and model values to reject invalid input before it reaches rendering.
- Changed an invalid transform to show a reloadable placeholder instead of dropping the model.
- Changed the minimum Forge, Fabric Loader, and Fabric API versions; older loaders are rejected.
- Changed animations to keep their own clock, so a finished animation no longer jumps back.
- Removed `set_animation`; use `animation set entity <targets> <state>` instead.
- Added `behavior set` to freeze a host entity, so a `sit` or `death` clip no longer walks away.
- Added named Blockbench clips and host hooks for custom animations without a fixed state.
- Added `sit` as a standard animation state and Blockbench clip for all body types.
- Added animation discovery and metadata to list the clips of a model with their length.
- Added playback modes, transitions, repeats, and duration limits for controlled animations.
- Added `animation set` for a lasting animation; `clip`, `loop` or `once` decide if it repeats.
- Added `animation play`, `stop`, and `restart` for one-off animations on everyone watching.
- Improved the migration from schema `0.1.0` to `0.2.0` to keep the existing render profile.
- Improved playback queues, missing-clip warnings, and loops to stay bounded in long sessions.

### 1.7.0

- Fixed the head of an entity never turning towards what it looks at.
- Fixed cubes outside of an outliner group being dropped without any message.
- Fixed profiles without an explicit `texture` staying inactive because of a wrong texture path.
- Fixed a minor finding, like an unknown behavior mode, deactivating a whole server profile.
- Fixed repaired models being reported only once instead of after every resource reload.
- Fixed `modded_entity` models never deriving a texture path from the model file itself.
- Fixed single player profiles staying active after leaving, breaking models on a later server.
- Changed models with a missing texture to keep their shape with a pink placeholder texture.
- Changed the creative tabs to hide unknown models and render profiles from unexpected folders.
- Removed eight example entities that only repeated other examples with different numbers.
- Added a head look render option, so another mod can supply its own look direction.
- Added warnings for unknown fields, missing `schema_version`, one-sided `version` and hidden cubes.
- Added the reason and affected field of every failed profile to the log and `validate_profiles`.
- Added `scale`, part pose listener and forced animation state to the block entity render options.
- Improved error messages to name the underlying parser message and the affected texture file.
- Improved render performance by resolving bone names once and reusing render data per frame.
- Improved the render cache to drop only the least recently used entries instead of everything.
- Improved profile and render profile parsing to report the same problems in the same way.

### 1.6.0

- Added an `attack` animation state and Blockbench `attack` clip, driven by the attack swing.
- Added a vanilla-style arm swing for biped and winged humanoid models without an `attack` clip.
- Added a part pose API, so mods can anchor held items or attachments to animated model parts.
- Added `getItemAnchor` to the client API; `right_item` and `left_item` parts take precedence.
- Added `withAnimationState` to the render options to force an animation state.
- Improved performance by 10%.

### 1.5.0

- Fixed the entity and block entity creative tabs being empty on dedicated clients.
- Fixed spawn item icons rendering nothing on dedicated clients.
- Changed render profile IDs to match the server profile IDs, like `render_profiles/entity/<id>`.
- Changed `schema_version` to `0.2.0`.
- Removed `client.render_profile` from the server profile.
- Added an API to render by profile ID, with `scale`, displayed bounds and body type lookups.
- Added `listRenderableProfileIds` so mods like Easy NPC can list models on a dedicated client.
- Refactored code for maintainability and readability.

### 1.4.0 (beta)

- Fixed choppy body rotation of walking host entities.
- Added Blockbench keyframe animations `idle`, `walk`, `swim` and `fly`, picked automatically.
- Added `set_animation` to force an animation state on host entities.
- Added `swim` and `fly` animation states to the API.
- Added animations to the little explorer, stone turtle, dawn sparrow and coral drifter examples.
- Added entity and block entity spawn items for all example profiles.
- Added offset, rotation and scale to model parts for more complex models.
- Improved spawn item tooltips to show the behavior mode and movement type of entities.
- Improved render performance by caching resolved render states and fallback models per profile.
- Improved the API for mod integrations.
- Refactored code for maintainability and readability.

### 1.3.0 (beta)

- Added a stable API for mod integrations that lists all limits, types, and status codes.
- Added a generated JSON file that documents these limits, types, and status codes per version.
- Added a test that fails if the documented values and the actual code values no longer match.
- Added an optional `asset_fingerprint` so resource packs can ship alternate model styles.
- Added a migration hook to handle profiles from older `schema_version`s.
- Improved `version` matching to report a mismatch only when both sides are set and differ.

### 1.2.0 (beta)

- Fixed profile attributes `max_health` and `follow_range` not being applied to host entities.
- Removed unused mixins.
- Added a read-only profile catalog API for mod integrations, also filtered by body type.
- Added still and custom example presets covering all body types, plus a fast-moving example.
- Added case-insensitive bone name matching so `Body`, `body`, and `BODY` all resolve to `body`.

### 1.1.0 (beta)

- Fixed wrong UV mapping for some model parts.
- Fixed wrong block placements.
- Fixed rendering edge case with multiple texture definitions.
- Added additional model examples for different entity types.
- Added automatic face culling and model optimization to improve performance.
- Improved aquatic and ambient entity support.
- Improved performance by pre-building models and caching more.
- Improved the example models and textures.
- Refactored model parts to use typed part names, UV mappings and vectors.

### 1.0.0 (beta) 🚀

- Initial release for Minecraft 1.20.1.

[history]: https://github.com/MarkusBordihn/BOs-Easy-Model-Entities/commits/26.4.1
