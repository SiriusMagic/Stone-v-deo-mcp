# Mapa de código de Stone (Android)

Generado por `tools/update_map.py`. Lee este mapa, abre solo el archivo que necesitas y,
si es grande, busca con grep la función antes de leerlo entero.

## app/
- `MainActivity.kt` (138) Volume keys drive Stone's own overlay;

## app/automation/actions
- `AutomationHost.kt` (96) What the running app offers to automation.
- `MetadataBatch.kt` (125) One item of a batch:
- `MetadataEdits.kt` (177) Tag, lyrics and cover edits made by agents.
- `StoneAction.kt` (85) How dangerous an action is;
- `StoneActions.kt` (134) Catalogue of Stone actions, grouped by domain:
- `StoneAgentActions.kt` (41) Tools that help agents help themselves:
- `StoneAutomation.kt` (161) A CRITICAL action waiting for the user's answer on screen.
- `StoneBulkActions.kt` (81) Many songs at once:
- `StoneGuide.kt` (55) Discovery help for agents:
- `StoneJobs.kt` (125) Background batches for agents.
- `StoneLibraryEditActions.kt` (161) Bulk tools:
- `StoneLookActions.kt` (95) Appearance and settings actions:
- `StoneMediaActions.kt` (226) Queue, equalizer, video and library-view actions (added in 1.6.7).
- `StoneMetadataActions.kt` (143) Tags, lyrics and covers of songs and videos:
- `StoneSettingsActions.kt` (100) Favourites by id, playlist management, audio levels and the remaining Ajustes switches.
- `StoneSolutions.kt` (104) Dictionary of solutions for agents, like a skill they can look up:
- `StoneVideoActions.kt` (121) Stone Video 1.0.0 tools:

## app/automation/activity
- `ActivityLog.kt` (95) Keeps the agents' activity on the phone, so the last calls and their errors are still there after Stone is closed and an agent can read them with ston

## app/automation/auth
- `AccessMode.kt` (17) What a caller may do (Arka has WRITE).
- `AuthContext.kt` (22) Who is making the request being executed:

## app/automation/ipc
- `HubIpc.kt` (171) Copy of `familia` › hub (Inicio repo), the same in every app of the family;
- `StoneMcp.kt` (103) Stone's tools for Arka (Gateway Hub):

## app/data/library
- `NotificationAlarmReceiver.kt` (21) Fires the scheduled summary / reminder, and restores the alarms after a reboot or update.

## app/data/library/artwork
- `ArtworkLoader.kt` (191) Only visible artwork is loaded.
- `CoverDownloader.kt` (78) Downloads a cover image from the internet (https only) and returns it as a JPEG of at most 1600 px, ready to embed in a file.

## app/data/library/lyrics
- `EmbeddedLyricsReader.kt` (91) Lyrics embedded in the file:
- `LrcLibClient.kt` (66) Lyrics found online:
- `LyricsIndex.kt` (77) Which songs have lyrics, for the "LETRAS" badge, the "Con letras" list and sorting.
- `LyricsMatcher.kt` (61) What to search for a song:
- `LyricsOverrides.kt` (39) User-entered lyrics are durable data and intentionally live outside the disposable library cache.
- `LyricsTextCleaner.kt` (27) Cleans lyrics copied from a web page:

## app/data/library/notifications
- `NewFilesNotifier.kt` (96) "Notificación de nuevos archivos":
- `NotificationScheduler.kt` (51) Ajustes › Notificaciones:

## app/data/library/scan
- `DeviceMediaScanner.kt` (100) Runtime permission needed to read every song and video indexed by Android.
- `FolderScanner.kt` (77) Uses Stone's selected SAF folder;
- `ImportedLibraryStore.kt` (39) Legacy app-private media index kept so imports from older releases remain playable.
- `LibraryCache.kt` (62) Disposable index only;
- `LibraryRepository.kt` (111) Whole-device scanning is on and Android granted the media permission.
- `NotMusic.kt` (16) Files other apps leave in Android's media index that are not music, such as their automatic backups ("AutoBackup_20261115_205503821", album "All data
- `SongJson.kt` (60) Stable representation shared by the library cache and legacy app-private media index.

## app/data/library/tags
- `AudioMetadataReader.kt` (43) Port of Stone's metadata reader, without its React Native bridge.
- `AudioTagEditor.kt` (94) New front cover (JPEG/PNG bytes) or null to keep the current one.
- `AudioTagWriters.kt` (261) Pure tag builders (no I/O) so they can be unit tested.
- `EditJournal.kt` (73) What a tag, lyrics or cover edit replaced, so it can be undone.
- `MediaFileIo.kt` (175) Shared file access for the tag editors.
- `Mp4Atoms.kt` (196) Pure MP4 box logic for metadata editing.
- `Mp4MetadataWriter.kt` (177) Streams an MP4/M4V edit without loading the media into memory.
- `TagFieldRules.kt` (28) Simple checks for the tag editors' fields, shown under the field that caused them.
- `TagSuggestions.kt` (34) A possible set of tags for a song, with how sure Stone is that it is the same song (0-1).
- `TitleCleaner.kt` (43) Leaves only the real song title in names copied from YouTube and similar sites:
- `VideoMetadata.kt` (284) Comma separated keywords, stored as the MP4 `keyw` tag.

## app/data/library/user
- `LibraryUserStore.kt` (70) One database read, with no zero-count entries retained in the UI state.
- `PlaylistCoverStore.kt` (72) Copies selected playlist artwork into app-private storage so it remains available later.
- `RenameTemplate.kt` (50) Values a rename template can use for one item.
- `SongActions.kt` (124) Shares several songs or videos in one chooser.
- `SongDispositionStore.kt` (27) Ids whose file was removed from the device;
- `SongFileDeleter.kt` (30) Removes the physical media file.

## app/data/library/web
- `WebPacer.kt` (83) The service said "too many requests" (HTTP 429);

## app/data/persistence
- `CrashLog.kt` (43) Keeps the last crash on the phone ("Stone se detuvo"), so it can be read and sent from Ajustes › Diagnóstico.
- `LookImages.kt` (42) Private copies of images chosen in Personalizado (background, avatar, shortcut icon).
- `PlaybackDataStore.kt` (52) Optional extracted cover used to rebuild system media artwork after restart.
- `StoneDatabase.kt` (91) Versioned source of truth for user-created Stone data.
- `StoneSettings.kt` (149) Last custom duration chosen in the sleep timer (minutes).

## app/data/video
- `SubtitleFinder.kt` (97) Finds subtitle files next to a video by name («Peli.mp4» → «Peli.srt», «Peli.es.vtt»), without new permissions:
- `SubtitleImport.kt` (75) A chosen subtitle file is read once (at most [SubtitleText.MAX_BYTES]), turned into UTF-8 (UTF-16 with BOM and Latin-1 are understood) and kept as a s
- `VideoMemoryStore.kt` (82) A subtitle file the user linked to a video (picked with the system picker or found next to it).
- `VideoPrivacyStore.kt` (138) Which videos are in the private folder and which folders the user hid.

## app/feature/library
- `LibraryOrdering.kt` (42) The library list as shown:
- `LibraryScreen.kt` (223) Every indexed file, private and hidden-folder ones included (only for Carpeta privada / Carpetas visibles).
- `LibraryViewModel.kt` (191) What the library screen shows.
- `LibraryViewState.kt` (13) Library order shared by the sort sheet and automation (MCP mode), so both stay in sync.
- `QuickActions.kt` (28) Single source of truth for home shortcuts.

## app/feature/library/components
- `HomeNavigationRail.kt` (69)
- `LandscapeLibraryHeading.kt` (39)
- `LayoutSelector.kt` (53) Compact / list / "Grande" switch, icons only;
- `LibraryContent.kt` (175) Callbacks used by long-press selection in the library lists.
- `LibraryEmptyState.kt` (41) What an empty library tab shows («Estados y errores»):
- `LibraryHeader.kt` (94)
- `LibraryLayoutFrame.kt` (27) One content call site keeps the library alive when its surrounding layout changes.
- `LibrarySearch.kt` (44)
- `LibrarySelection.kt` (85) "N seleccionado" header with back and select-all, shown after a long press.
- `LibrarySheets.kt` (77) Newest first:
- `LibrarySongRow.kt` (71)
- `LibraryTabs.kt` (73) Stone Video:
- `RecentlyDeletedSheet.kt` (116) Trash:
- `SelectionBadge.kt` (120) Medidas de un check de selección:
- `SongGridCard.kt` (34) Song card of the "Grande" layout:

## app/feature/library/video
- `HiddenFoldersSheet.kt` (54) Ajustes › Carpetas visibles:
- `VideoGridCard.kt` (208)
- `VideoHistorySheet.kt` (71) Ajustes › Historial de videos:
- `VideoLibraryContent.kt` (135)
- `VideoLibraryLayout.kt` (16) Presentation used by the portrait video library.
- `VideoSelection.kt` (60) Long-press selection for video grids/lists (Videos, Shorts, Movies).

## app/feature/onboarding
- `OnboardingScreen.kt` (91) First launch, drawn over the app so the library underneath is already loading:

## app/feature/player
- `ActivityLookup.kt` (13) The Activity behind a Compose context (rotation, brightness, picture-in-picture).
- `CompactPlayerControls.kt` (88)
- `LandscapePlayerPanel.kt` (80)
- `LandscapeVinylPlayer.kt` (192) One full turn of the record moves the song this far (like scratching a real vinyl).
- `LibraryPlaybackPane.kt` (79)
- `MiniPlayer.kt` (135)
- `MiniPlayerOptionsPanel.kt` (64) Right-side options panel used only by the horizontal mini player.
- `PlayerArtwork.kt` (57) Cover in the portrait player, in the shape chosen in Ajustes › Personalizado:
- `PlayerProgress.kt` (72)
- `PlayerScreen.kt` (265) Horizontal swipe changes tracks;
- `SongTint.kt` (32) Colour taken from the current song's artwork, used by the queue and option sheets.

## app/feature/player/lyrics
- `LyricPhrase.kt` (45) One phrase on a single line, left aligned.
- `LyricsAutoSearch.kt` (74) "Buscar automáticamente":
- `LyricsClock.kt` (91) The song's lyrics:
- `LyricsFileSync.kt` (45) Copies saved lyrics into the song file itself (MP3 USLT, FLAC LYRICS, M4A ©lyr), so they travel with the file when it is shared or opened in another p
- `LyricsSearchBrowser.kt` (125) Search engines offered as chips;
- `LyricsSheet.kt` (227)
- `LyricsWebExtractor.kt` (60) Finds the lyrics on the page open in the lyrics browser.
- `PlayerLyricChip.kt` (89) Compact lyric window under the player controls:

## app/feature/player/sheets
- `PlayerSheetsHost.kt` (90) Shared by the full player and the home dock;
- `PlayerSheetsState.kt` (37) Item whose shared options menu is open;
- `PlayerToolsSheets.kt` (366) Song currently played as audio only;
- `QueueSheet.kt` (243) Outlined "LETRAS" label in front of the subtitle of songs that have lyrics.
- `RecommendationsSheet.kt` (80) Songs to play after [current]:

## app/feature/player/tags
- `AudioTagEditorSheet.kt` (160) "Editar etiquetas":
- `MediaWriteGate.kt` (35) Runs a write action on a media file, first asking Android for write consent when the file comes from the device-wide MediaStore index (Android 11+).
- `TagEditorParts.kt` (107) Full-screen editor frame:
- `TagSuggestDialog.kt` (93) Results of "Completar etiquetas":
- `VideoTagEditorSheet.kt` (162) "Editar información de video":

## app/feature/player/video
- `LandscapeVideoChrome.kt` (173) Which right-hand panel is open over the landscape video.
- `LandscapeVideoPreviewPanel.kt` (302) Video-specific preview used by the horizontal library layout.
- `PortraitVideoChrome.kt` (121) Portrait video controls:
- `VideoControlPreferences.kt` (83) Secondary actions that can be shown below a video preview or player.
- `VideoControlRow.kt` (114) Renders the user-configurable secondary video actions in their saved order.
- `VideoGestureDetector.kt` (120) What the picture does with each kind of touch;
- `VideoGestureIndicators.kt` (113) Brightness/volume:
- `VideoGestures.kt` (154) Live horizontal seek:
- `VideoOptionsSheet.kt` (223) Video ⋮ menu.
- `VideoPlayers.kt` (131) Controls stay visible;
- `VideoPreferences.kt` (81) How the video is fitted inside its available bounds.
- `VideoSidePanels.kt` (144) ⋮ menu of the landscape video:
- `VideoSubtitlePicker.kt` (88) Subtitles of the video that is playing:
- `VideoTimeline.kt` (142) A bounded, YouTube-like preview strip.
- `VideoViewState.kt` (28) What a horizontal swipe on the picture does.

## app/feature/privatefolder
- `PrivateFolderDialogs.kt` (85) Create a PIN (typed twice) or unlock with it.
- `PrivateFolderSheet.kt` (157) While the private folder (or its PIN) is on screen, the error report takes no screenshot.

## app/feature/settings
- `HubIpcSettings.kt` (99) Ajustes › «Conexión IPC con Gateway Hub» (FAMILIA.md §3):
- `LegalScreens.kt` (59) Where "Calificarnos" sends people until Stone is on Google Play.
- `LibraryScanSettings.kt` (62) Whole-device scanning (MediaStore + permission) and automatic rescans on open.
- `NotificationSettings.kt` (109) Ajustes › Notificaciones, in one place:
- `SettingsMiscDetails.kt` (94)
- `SettingsParts.kt` (42)
- `SettingsScreens.kt` (233) Languages Stone ships complete translations for (names in their own language).
- `SettingsShortcutsDetail.kt` (178) A tap moves once;
- `SystemDiagnosticsDetail.kt` (226)
- `VideoControlSettings.kt` (80)
- `WidgetSettings.kt` (61) Ajustes › Widgets:

## app/feature/settings/feedback
- `CrashReportCard.kt` (41) Ajustes › Diagnóstico:
- `FeedbackFormParts.kt` (117) Visual pieces of the feedback form;
- `FeedbackReport.kt` (166)
- `ReportScreenshot.kt` (60) Captures what the user is looking at when they ask to report a problem, so they don't have to take a screenshot and attach it from the gallery.

## app/feature/settings/look
- `LookArtworkShape.kt` (55) Title and hint of each player artwork shape, in the order shown in Ajustes.
- `LookBackgroundEditor.kt` (67) Background photo options:
- `LookColorEditor.kt` (61) Mixer for the free accent colour:
- `LookColorPalette.kt` (51) Touch palette:
- `LookSettings.kt` (120) Ajustes › Personalizado:
- `LookSettingsParts.kt` (96) Small building blocks shared by the Personalizado screens.
- `ThemeExtras.kt` (50) Top of "Temas y personalización":

## app/playback
- `ExternalOpen.kt` (37) «Abrir con Stone» from another app (Luma, a file manager):
- `StonePlaybackService.kt` (501) Sole owner of playback;
- `StoneWidgetProvider.kt` (110) Home-screen player (4×2):

## app/playback/audio
- `AndroidVolumeMapper.kt` (33) Conversion between Android's discrete STREAM_MUSIC levels and Stone's native 0..100% display.
- `AudioGenreAnalyzer.kt` (49) On-demand metadata classifier.
- `GenreEqualizer.kt` (45) Equalizer by genre:
- `PlaybackEqualizer.kt` (89) Read-only state used by the audio investigation;
- `PlaybackVolumeBoost.kt` (164) A percentage above 100 maps to a logarithmic gain;

## app/playback/control
- `PlaybackViewModel.kt` (780) [gain] is a software attenuation applied on top of Android's volume.
- `PrivatePlayback.kt` (20) What Android's media controls get for a video in the private folder:
- `RequestedItemGuard.kt` (26) Keeps the song the user just tapped as the current one while the player loads the new list.
- `StoneEcoEngine.kt` (132) Lightweight playback policy.
- `SubtitleControl.kt` (104) One entry of the subtitle list:
- `SystemArtworkOverlay.kt` (114) Builds the artwork sent to Android's media controls without changing the artwork embedded in, or next to, the user's media file.
- `TrackTransitions.kt` (120) Song-to-song transitions on Stone's single player (no second decoder):
- `VideoSession.kt` (178) Stone Video's per-video layer on the shared player:

## app/playback/diagnostics
- `AudioDiagnostics.kt` (213) Read-only audio tracing used while investigating volume changes.
- `DiagnosticsReportExporter.kt` (33)
- `PerformanceDiagnostics.kt` (88) /proc exposes this count without allocating a stack trace for every thread.

## app/ui
- `AutomationBridge.kt` (203) Registers the running UI as the automation host (so agents use the same view models as the buttons) and shows the confirmation dialog for actions that
- `StoneApp.kt` (474) Mini player button:

## app/ui/components
- `BurstHeart.kt` (133) Un corazoncito del estallido:
- `SegmentBar.kt` (107) Reglas puras de la barra de segmentos (sin Compose), con pruebas.
- `SleepTimerIndicator.kt` (101) Shows the active sleep timer using the sun by day and the moon by night.
- `StoneArtwork.kt` (28)
- `StoneAvatar.kt` (17) The chosen mascot (same as the home-screen icon), or the image the user picked in Personalizado.
- `StoneIcon.kt` (53)
- `StoneStates.kt` (231) What a screen is showing:

## app/ui/system
- `Connectivity.kt` (58) Whether the phone has internet, for «Sin conexión» (copy of familia › Connectivity;
- `ImmersiveSystemBarsController.kt` (416) The single owner of system-bar visibility for Stone's Activity and Compose dialog windows.
- `ShakeDetector.kt` (53) Detects a deliberate shake from linear acceleration, not from the constant pull of gravity.
- `VolumeOverlay.kt` (110) Compact volume card.

## app/ui/theme
- `LauncherIcon.kt` (78) Stone's mascots.
- `StoneBackdrop.kt` (64) Theme backdrop:
- `StoneLook.kt` (140) Accent colour that replaces Stone's gold everywhere (lines, highlights, active icons).
- `StoneTheme.kt` (105) Accent ("dorado" by default);

## core/
- `HomeLayout.kt` (39) Pure window policy:
- `HubSession.kt` (62) The signed IPC session with Arka (FAMILIA.md §3).
- `LibraryVisibility.kt` (16) What the library (and therefore Arka) may see:
- `LyricTimeline.kt` (33) Where playback is inside the lyrics:
- `Lyrics.kt` (106) One word of an enhanced LRC line (`<mm:ss.xx>word`);
- `MonotonicDeadline.kt` (35) Time since the phone started ([elapsedMs]) and which start it is ([boot];
- `PinHash.kt` (54) The private folder's PIN is never stored:
- `RefreshPolicy.kt` (21) Event-triggered only.
- `Song.kt` (35) Optional artwork extracted from a Stone package.
- `SubtitleFiles.kt` (48) External subtitle files next to a video:
- `SubtitleText.kt` (39) A subtitle file read as text before the player gets it:
- `VideoGestureMath.kt` (109) Pure maths of Stone Video's gestures on the picture (no Compose), with tests.
- `VideoKind.kt` (38) Pure rules that sort videos into Stone Video's tabs (Shorts, MV).
- `VideoResume.kt` (51) Stone Video's own rule for «seguir donde lo dejaste», per video.
