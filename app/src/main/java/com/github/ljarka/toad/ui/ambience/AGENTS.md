# app/ui/ambience — AGENTS.md

Full-screen forest mindfulness & meditation mode (looping vertical video + nature sounds).

## Files

- `ForestAmbienceScreen.kt` — full-screen calm forest sanctuary opened from the top-right icon on `FeedScreen` (`route = "ambience?sceneId={sceneId}"`). Plays the scene's bundled vertical looping forest `.mp4` via Media3 `ExoPlayer` (`RESIZE_MODE_ZOOM`, `REPEAT_MODE_ONE`, muted), paired with offline ambient sound pills (`Las`, `Deszcz`, `Strumień`, `Wodospad`, `Cisza`) that switch both sound and matching scene, tap-to-hide chrome, and a "Rozpocznij spacer w lesie" CTA.
